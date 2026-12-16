package lk.timbertrack.reporting.fr55_export_scheduled.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.error.ApiException;
import lk.timbertrack.core.error.NotFoundException;
import lk.timbertrack.core.error.PlatformErrorCode;
import lk.timbertrack.core.security.CurrentUser;
import lk.timbertrack.core.web.ApiPaths;
import lk.timbertrack.reporting.common.service.ReportRenderer;
import lk.timbertrack.reporting.fr55_export_scheduled.api.dto.ShareLinkView;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * A time-limited link to a delivered run's file. The token is shown once; only its SHA-256 is stored. Opening the link
 * needs a signed-in TimberTrack user, counts the access, and fails with 410 LINK_EXPIRED once expired or revoked.
 */
@Service
public class ShareLinkService {

    public static final String TABLE = "reporting.shared_links";
    public static final int DEFAULT_DAYS = 7;
    public static final int MAX_DAYS = 30;
    private static final SecureRandom RANDOM = new SecureRandom();

    private final NamedParameterJdbcTemplate jdbc;
    private final ReportRunService runs;
    private final AuditService audit;

    public ShareLinkService(NamedParameterJdbcTemplate jdbc, ReportRunService runs, AuditService audit) {
        this.jdbc = jdbc;
        this.runs = runs;
        this.audit = audit;
    }

    @Transactional
    public ShareLinkView create(long runId, Integer days) {
        int valid = days == null ? DEFAULT_DAYS : days;
        if (valid < 1 || valid > MAX_DAYS) {
            throw new ApiException(PlatformErrorCode.VALIDATION_FAILED, "A link works for 1 to " + MAX_DAYS + " days", Map.of("maxDays", MAX_DAYS));
        }
        if (!"DELIVERED".equals(runs.get(runId).status())) {
            throw new ApiException(PlatformErrorCode.INVALID_STATUS, "Only a delivered run can be shared");
        }
        byte[] random = new byte[32];
        RANDOM.nextBytes(random);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(random);
        Instant expires = Instant.now().plus(valid, ChronoUnit.DAYS).truncatedTo(ChronoUnit.SECONDS);
        Long id = jdbc.queryForObject("""
                INSERT INTO reporting.shared_links (run_id, token_hash, expires_at, created_by, updated_by)
                VALUES (:run, :hash, :expires, :by, :by) RETURNING id
                """, new MapSqlParameterSource("run", runId).addValue("hash", sha256(token)).addValue("expires", Timestamp.from(expires))
                .addValue("by", CurrentUser.requireId()), Long.class);
        audit.record("SHARE", TABLE, id, null, Map.of("runId", runId, "expiresAt", expires.toString()));
        return new ShareLinkView(String.valueOf(id), token, ApiPaths.V1 + "/reports/shared/" + token, expires);
    }

    /** The file behind a link. 404 for an unknown token, 410 LINK_EXPIRED once expired or revoked. */
    @Transactional
    public ReportRenderer.Rendered open(String token) {
        List<Map<String, Object>> rows = jdbc.queryForList("""
                SELECT id, run_id, revoked, expires_at < now() AS expired FROM reporting.shared_links WHERE token_hash = :hash FOR UPDATE
                """, Map.of("hash", sha256(token == null ? "" : token)));
        if (rows.isEmpty()) {
            throw new NotFoundException("shared link", "(token)");
        }
        Map<String, Object> link = rows.get(0);
        if (Boolean.TRUE.equals(link.get("revoked")) || Boolean.TRUE.equals(link.get("expired"))) {
            throw new ApiException(ExportErrorCode.LINK_EXPIRED, "This link has expired. Ask for a new one.");
        }
        jdbc.update("UPDATE reporting.shared_links SET access_count = access_count + 1, updated_at = now() WHERE id = :id",
                Map.of("id", link.get("id")));
        return runs.file(((Number) link.get("run_id")).longValue());
    }

    static String sha256(String token) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException(ex);
        }
    }
}
