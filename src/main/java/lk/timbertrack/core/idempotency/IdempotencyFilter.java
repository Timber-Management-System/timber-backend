package lk.timbertrack.core.idempotency;

import com.fasterxml.jackson.databind.ObjectMapper;
import lk.timbertrack.core.error.PlatformErrorCode;
import lk.timbertrack.core.security.CurrentUser;
import lk.timbertrack.core.web.ApiPaths;
import lk.timbertrack.core.web.JsonErrorWriter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.Part;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import org.springframework.boot.autoconfigure.security.SecurityProperties;
import org.springframework.core.annotation.Order;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.util.ContentCachingResponseWrapper;

/**
 * Idempotency-Key header (UUID) on POST: the first request runs and its response is stored for 24 hours in
 * admin.idempotency_keys. A retry with the same key and body gets the stored response (header
 * Idempotent-Replayed: true). Same key with a different body: 422 IDEMPOTENCY_KEY_REUSED.
 * Runs after Spring Security, so the user is known.
 */
@Component
@Order(SecurityProperties.DEFAULT_FILTER_ORDER + 10)
public class IdempotencyFilter extends OncePerRequestFilter {

    public static final String HEADER = "Idempotency-Key";

    private final JdbcTemplate jdbc;
    private final JsonErrorWriter errors;
    private final ObjectMapper objectMapper;

    public IdempotencyFilter(JdbcTemplate jdbc, JsonErrorWriter errors, ObjectMapper objectMapper) {
        this.jdbc = jdbc;
        this.errors = errors;
        this.objectMapper = objectMapper;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !"POST".equalsIgnoreCase(request.getMethod()) || request.getHeader(HEADER) == null
                || !request.getRequestURI().startsWith(ApiPaths.V1);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        UUID key;
        try {
            key = UUID.fromString(request.getHeader(HEADER).trim());
        } catch (IllegalArgumentException ex) {
            errors.write(response, PlatformErrorCode.VALIDATION_FAILED, "Idempotency-Key must be a UUID");
            return;
        }
        Long userId = CurrentUser.idOrNull();
        if (userId == null) {
            chain.doFilter(request, response);
            return;
        }
        // A file upload must stay readable by the servlet container, so its parts are fingerprinted instead of the raw body.
        HttpServletRequest forward = request;
        String content;
        if (isMultipart(request)) {
            try {
                content = describeParts(request);
            } catch (IllegalStateException ex) {
                chain.doFilter(request, response); // too large: the normal upload error handling answers
                return;
            }
        } else {
            CachedBodyRequest cached = new CachedBodyRequest(request);
            content = new String(cached.body(), StandardCharsets.UTF_8);
            forward = cached;
        }
        String hash = sha256(request.getMethod() + " " + request.getRequestURI() + "\n" + content);
        int claimed = jdbc.update("""
                INSERT INTO admin.idempotency_keys (idem_key, user_id, request_hash, expires_at, created_by)
                VALUES (?, ?, ?, now() + interval '24 hours', ?)
                ON CONFLICT (idem_key, user_id) DO UPDATE
                   SET request_hash = EXCLUDED.request_hash, response_status = NULL, response_body = NULL,
                       expires_at = EXCLUDED.expires_at, version = admin.idempotency_keys.version + 1, updated_at = now()
                 WHERE admin.idempotency_keys.expires_at < now()
                """, key, userId, hash, userId);
        if (claimed == 0) {
            replay(key, userId, hash, response);
            return;
        }
        ContentCachingResponseWrapper wrapped = new ContentCachingResponseWrapper(response);
        try {
            chain.doFilter(forward, wrapped);
        } finally {
            int status = wrapped.getStatus();
            if (status < 500) {
                String body = new String(wrapped.getContentAsByteArray(), StandardCharsets.UTF_8);
                jdbc.update("UPDATE admin.idempotency_keys SET response_status = ?, response_body = CAST(? AS jsonb), updated_at = now() "
                        + "WHERE idem_key = ? AND user_id = ?", status, isJson(body) ? body : null, key, userId);
            } else {
                jdbc.update("UPDATE admin.idempotency_keys SET expires_at = now(), updated_at = now() WHERE idem_key = ? AND user_id = ?",
                        key, userId);
            }
            wrapped.copyBodyToResponse();
        }
    }

    private void replay(UUID key, Long userId, String hash, HttpServletResponse response) throws IOException {
        Map<String, Object> row = jdbc.queryForMap(
                "SELECT request_hash, response_status, response_body::text AS body FROM admin.idempotency_keys WHERE idem_key = ? AND user_id = ?",
                key, userId);
        if (!hash.equals(String.valueOf(row.get("request_hash")).trim())) {
            errors.write(response, PlatformErrorCode.IDEMPOTENCY_KEY_REUSED, "This Idempotency-Key was already used for a different request");
            return;
        }
        if (row.get("response_status") == null) {
            errors.write(response, PlatformErrorCode.IDEMPOTENCY_IN_PROGRESS, "The first request with this Idempotency-Key is still running");
            return;
        }
        response.setStatus(((Number) row.get("response_status")).intValue());
        response.setHeader("Idempotent-Replayed", "true");
        Object body = row.get("body");
        if (body != null) {
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            response.setCharacterEncoding("UTF-8");
            response.getWriter().write(body.toString());
        }
    }

    private static boolean isMultipart(HttpServletRequest request) {
        String type = request.getContentType();
        return type != null && type.toLowerCase(Locale.ROOT).startsWith("multipart/");
    }

    /** Name, file name, size and content digest of each part (the boundary differs between retries, so it is left out). */
    private static String describeParts(HttpServletRequest request) throws IOException, ServletException {
        StringBuilder out = new StringBuilder();
        for (Part part : request.getParts()) {
            try (InputStream in = part.getInputStream()) {
                out.append(part.getName()).append('|').append(part.getSubmittedFileName()).append('|').append(part.getSize())
                        .append('|').append(HexFormat.of().formatHex(digest(in.readAllBytes()))).append('\n');
            }
        }
        return out.toString();
    }

    private boolean isJson(String body) {
        if (body == null || body.isBlank()) {
            return false;
        }
        try {
            objectMapper.readTree(body);
            return true;
        } catch (IOException ex) {
            return false;
        }
    }

    private static String sha256(String text) {
        return HexFormat.of().formatHex(digest(text.getBytes(StandardCharsets.UTF_8)));
    }

    private static byte[] digest(byte[] bytes) {
        try {
            return MessageDigest.getInstance("SHA-256").digest(bytes);
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException(ex);
        }
    }
}
