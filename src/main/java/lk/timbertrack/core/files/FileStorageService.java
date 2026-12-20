package lk.timbertrack.core.files;

import lk.timbertrack.core.config.AppProperties;
import lk.timbertrack.core.error.ApiException;
import lk.timbertrack.core.error.NotFoundException;
import lk.timbertrack.core.error.PlatformErrorCode;
import lk.timbertrack.core.security.CurrentUser;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.util.HexFormat;
import java.util.List;
import java.util.Set;
import org.apache.tika.Tika;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

/**
 * Stores uploads on disk (timbertrack.files.root) and their metadata in admin.files. The real file type is
 * detected from the bytes (Apache Tika), not trusted from the browser. Same bytes uploaded twice = one file.
 */
@Service
public class FileStorageService {

    static final Set<String> ALLOWED = Set.of("application/pdf", "image/png", "image/jpeg", "image/webp");

    private final JdbcTemplate jdbc;
    private final AppProperties props;
    private final Tika tika = new Tika();

    public FileStorageService(JdbcTemplate jdbc, AppProperties props) {
        this.jdbc = jdbc;
        this.props = props;
    }

    @Transactional
    public StoredFileResponse store(MultipartFile upload) throws IOException {
        long max = props.files().maxUploadMb() * 1024L * 1024L;
        if (upload.isEmpty()) {
            throw new ApiException(PlatformErrorCode.VALIDATION_FAILED, "The file is empty");
        }
        if (upload.getSize() > max) {
            throw new ApiException(PlatformErrorCode.FILE_TOO_LARGE, "Files can be at most " + props.files().maxUploadMb() + " MB");
        }
        byte[] bytes = upload.getBytes();
        String type = tika.detect(bytes, upload.getOriginalFilename());
        if (!ALLOWED.contains(type)) {
            throw new ApiException(PlatformErrorCode.FILE_TYPE_NOT_ALLOWED, "Only PDF, PNG, JPEG and WEBP files are allowed");
        }
        String sha = sha256(bytes);
        List<StoredFileResponse> existing = find("sha256 = ?", sha);
        if (!existing.isEmpty()) {
            return existing.get(0);
        }
        LocalDate today = LocalDate.now();
        String relative = String.format("%d/%02d/%s", today.getYear(), today.getMonthValue(), sha);
        Path target = Path.of(props.files().root()).resolve(relative).normalize();
        Files.createDirectories(target.getParent());
        try (InputStream in = upload.getInputStream()) {
            Files.copy(in, target, StandardCopyOption.REPLACE_EXISTING);
        }
        String name = safeName(upload.getOriginalFilename());
        Long me = CurrentUser.idOrNull();
        jdbc.update("""
                INSERT INTO admin.files (sha256, original_name, content_type, size_bytes, storage_path, uploaded_by, uploaded_at, created_by, updated_by)
                VALUES (?, ?, ?, ?, ?, ?, now(), ?, ?)
                """, sha, name, type, (long) bytes.length, relative, me, me, me);
        return find("sha256 = ?", sha).get(0);
    }

    /**
     * Stores a file the system made itself (for example a compliance report PDF). Same checks on type, no size limit
     * from the upload settings. Same bytes stored twice = one file.
     */
    @Transactional
    public StoredFileResponse storeGenerated(String fileName, byte[] bytes) throws IOException {
        String type = tika.detect(bytes, fileName);
        if (!ALLOWED.contains(type)) {
            throw new IllegalArgumentException("Generated files must be PDF or an image, not " + type);
        }
        String sha = sha256(bytes);
        List<StoredFileResponse> existing = find("sha256 = ?", sha);
        if (!existing.isEmpty()) {
            return existing.get(0);
        }
        LocalDate today = LocalDate.now();
        String relative = String.format("%d/%02d/%s", today.getYear(), today.getMonthValue(), sha);
        Path target = Path.of(props.files().root()).resolve(relative).normalize();
        Files.createDirectories(target.getParent());
        Files.write(target, bytes);
        Long me = CurrentUser.idOrNull();
        jdbc.update("""
                INSERT INTO admin.files (sha256, original_name, content_type, size_bytes, storage_path, uploaded_by, uploaded_at, created_by, updated_by)
                VALUES (?, ?, ?, ?, ?, ?, now(), ?, ?)
                """, sha, safeName(fileName), type, (long) bytes.length, relative, me, me, me);
        return find("sha256 = ?", sha).get(0);
    }

    public StoredFileResponse get(Long id) {
        List<StoredFileResponse> rows = find("id = ?", id);
        if (rows.isEmpty()) {
            throw new NotFoundException("admin.files", id);
        }
        return rows.get(0);
    }

    /** Path of the stored bytes. TODO(FR-09): check the user may read the record that owns this file. */
    public Path path(Long id) {
        String relative = jdbc.queryForObject("SELECT storage_path FROM admin.files WHERE id = ?", String.class, id);
        return Path.of(props.files().root()).resolve(relative).normalize();
    }

    private List<StoredFileResponse> find(String where, Object arg) {
        return jdbc.query("SELECT id, sha256, original_name, content_type, size_bytes, uploaded_at FROM admin.files WHERE " + where,
                (rs, i) -> {
                    Timestamp at = rs.getTimestamp("uploaded_at");
                    return new StoredFileResponse(rs.getLong("id"), rs.getString("sha256"), rs.getString("original_name"),
                            rs.getString("content_type"), rs.getLong("size_bytes"), at == null ? null : at.toInstant());
                }, arg);
    }

    private static String safeName(String name) {
        if (name == null || name.isBlank()) {
            return "upload";
        }
        String base = Path.of(name).getFileName().toString();
        return base.replaceAll("[^A-Za-z0-9._ -]", "_");
    }

    private static String sha256(byte[] bytes) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException(ex);
        }
    }
}
