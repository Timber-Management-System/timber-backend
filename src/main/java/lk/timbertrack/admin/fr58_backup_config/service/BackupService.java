package lk.timbertrack.admin.fr58_backup_config.service;

import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalTime;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lk.timbertrack.admin.fr56_notifications.service.NotificationService;
import lk.timbertrack.admin.fr58_backup_config.api.dto.BackupRecordView;
import lk.timbertrack.admin.fr58_backup_config.api.dto.BackupResultRequest;
import lk.timbertrack.admin.fr58_backup_config.api.dto.BackupScheduleView;
import lk.timbertrack.admin.fr58_backup_config.api.dto.BackupSummaryView;
import lk.timbertrack.admin.fr58_backup_config.api.dto.PendingWorkResponse;
import lk.timbertrack.admin.fr58_backup_config.api.dto.RestoreRequest;
import lk.timbertrack.admin.fr58_backup_config.api.dto.RestoreResultRequest;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.error.ApiException;
import lk.timbertrack.core.error.NotFoundException;
import lk.timbertrack.core.error.PlatformErrorCode;
import lk.timbertrack.core.security.CurrentUser;
import lk.timbertrack.core.time.CompanyClock;
import lk.timbertrack.core.web.PageQuery;
import lk.timbertrack.core.web.PageResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * FR-58 backups. The application keeps the register and the requests; the backup container on the server runs
 * pg_dump and pg_restore and reports back through {@link #recordBackupResult} and {@link #recordRestoreResult}
 * (SDD 6.12). Only one backup or restore at a time (FR-58.2). Rows are never deleted (BR-09).
 */
@Service
public class BackupService {

    public static final String RESTORE_WORD = "RESTORE";
    private static final DateTimeFormatter CODE_TIME = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss");

    private static final String COLUMNS = """
            SELECT b.id, b.code, COALESCE(b.started_at, b.created_at) AS created_at, b.type, b.status, b.size_bytes, b.error,
                   b.finished_at, b.restore_requested_at, b.restored_at, b.restore_error, u.full_name AS created_by_name
              FROM admin.backups b
              LEFT JOIN auth.users u ON u.id = b.requested_by
            """;

    private final NamedParameterJdbcTemplate jdbc;
    private final AuditService audit;
    private final PasswordEncoder passwordEncoder;
    private final NotificationService notifications;
    private final Path backupDir;

    public BackupService(NamedParameterJdbcTemplate jdbc, AuditService audit, PasswordEncoder passwordEncoder,
            NotificationService notifications, @Value("${timbertrack.backup.dir:./backups}") String backupDir) {
        this.jdbc = jdbc;
        this.audit = audit;
        this.passwordEncoder = passwordEncoder;
        this.notifications = notifications;
        this.backupDir = Path.of(backupDir).toAbsolutePath().normalize();
    }

    // ---- register ----------------------------------------------------------------------------------------------

    /** FR-58.1: newest first; filter type = AUTO, MANUAL or SAFETY. */
    @Transactional(readOnly = true)
    public PageResponse<BackupRecordView> list(PageQuery page, String type) {
        MapSqlParameterSource p = new MapSqlParameterSource();
        String where = "";
        if (type != null && !type.isBlank()) {
            where = " WHERE b.type = :type";
            p.addValue("type", type.trim().toUpperCase(java.util.Locale.ROOT));
        }
        Long total = jdbc.queryForObject("SELECT count(*) FROM admin.backups b" + where, p, Long.class);
        p.addValue("limit", page.size()).addValue("offset", (long) page.pageIndex() * page.size());
        List<BackupRecordView> rows = jdbc.query(COLUMNS + where + " ORDER BY COALESCE(b.started_at, b.created_at) DESC, b.id DESC "
                + "LIMIT :limit OFFSET :offset", p, (rs, i) -> view(rs));
        return new PageResponse<>(rows, page.pageNumber(), page.size(), total == null ? 0 : total);
    }

    @Transactional(readOnly = true)
    public BackupRecordView get(Long id) {
        return jdbc.query(COLUMNS + " WHERE b.id = :id", new MapSqlParameterSource("id", id), (rs, i) -> view(rs)).stream()
                .findFirst().orElseThrow(() -> new NotFoundException("admin.backups", id));
    }

    @Transactional(readOnly = true)
    public BackupSummaryView summary() {
        BackupScheduleView schedule = schedule();
        Map<String, Object> last = jdbc.getJdbcTemplate().queryForList(
                "SELECT finished_at, status FROM admin.backups WHERE status <> 'RUNNING' AND finished_at IS NOT NULL "
                        + "ORDER BY finished_at DESC LIMIT 1").stream().findFirst().orElse(Map.of());
        MapSqlParameterSource p = new MapSqlParameterSource("days", schedule.retentionDays());
        Map<String, Object> kept = jdbc.queryForMap("""
                SELECT min(finished_at) AS oldest, COALESCE(sum(size_bytes), 0) AS used FROM admin.backups
                 WHERE status = 'SUCCESS' AND finished_at >= now() - make_interval(days => :days)
                """, p);
        Long limit = jdbc.getJdbcTemplate().queryForObject(
                "SELECT COALESCE((\"values\"->>'storageLimitBytes')::bigint, 53687091200) FROM admin.system_settings WHERE section = 'backup'",
                Long.class);
        return new BackupSummaryView(instant(last.get("finished_at")), (String) last.get("status"), nextRun(schedule),
                schedule.retentionDays(), instant(kept.get("oldest")), ((Number) kept.get("used")).longValue(),
                limit == null ? 53_687_091_200L : limit);
    }

    // ---- run now and restore -------------------------------------------------------------------------------------

    /** FR-58.2: asks the backup container for a MANUAL backup now. 409 OPERATION_IN_PROGRESS while one runs. */
    @Transactional
    public BackupRecordView requestBackup() {
        lockRegister();
        refuseWhileBusy();
        Long id = insertRequest("MANUAL");
        BackupRecordView out = get(id);
        audit.record("CREATE", "admin.backups", id, null, out);
        return out;
    }

    /**
     * FR-58.3: restore a successful backup after the administrator types their password again and the word RESTORE.
     * A SAFETY backup of the current data is requested first; the backup container runs it, then the restore.
     */
    @Transactional
    public BackupRecordView requestRestore(Long id, RestoreRequest request) {
        if (!RESTORE_WORD.equals(request.confirmation().trim())) {
            throw new ApiException(BackupErrorCode.INVALID_CONFIRMATION, "Type " + RESTORE_WORD + " to confirm the restore");
        }
        Long me = CurrentUser.requireId();
        String hash = jdbc.queryForObject("SELECT password_hash FROM auth.users WHERE id = :me", new MapSqlParameterSource("me", me),
                String.class);
        if (hash == null || !passwordEncoder.matches(request.password(), hash)) {
            audit.record("RESTORE_REFUSED", "admin.backups", id, null, Map.of("reason", "wrong password"));
            throw new ApiException(BackupErrorCode.INVALID_PASSWORD, "The password is not correct");
        }
        lockRegister();
        BackupRecordView target = get(id);
        String fileName = jdbc.queryForObject("SELECT file_name FROM admin.backups WHERE id = :id", new MapSqlParameterSource("id", id),
                String.class);
        if (!"SUCCESS".equals(target.status()) || fileName == null) {
            throw new ApiException(BackupErrorCode.BACKUP_NOT_RESTORABLE, "Only a successful backup with a file can be restored");
        }
        refuseWhileBusy();
        Long safety = insertRequest("SAFETY");
        jdbc.update("UPDATE admin.backups SET restore_requested_at = now(), restore_requested_by = :me, restored_at = NULL, "
                + "restore_error = NULL, updated_at = now(), updated_by = :me, version = version + 1 WHERE id = :id",
                new MapSqlParameterSource("me", me).addValue("id", id));
        Map<String, Object> change = new LinkedHashMap<>();
        change.put("restoreOf", target.code());
        change.put("safetyBackupId", safety);
        audit.record("RESTORE_REQUESTED", "admin.backups", id, null, change);
        return get(id);
    }

    /** FR-58.4: the backup file, for administrators only. The download is audited. */
    @Transactional
    public Resource download(Long id) {
        BackupRecordView backup = get(id);
        String fileName = jdbc.queryForObject("SELECT file_name FROM admin.backups WHERE id = :id", new MapSqlParameterSource("id", id),
                String.class);
        if (!"SUCCESS".equals(backup.status()) || fileName == null) {
            throw new NotFoundException("backup file", id);
        }
        Path file = backupDir.resolve(fileName).normalize();
        if (!file.startsWith(backupDir) || !Files.isRegularFile(file)) {
            throw new NotFoundException("backup file", id);
        }
        audit.record("DOWNLOAD", "admin.backups", id, null, Map.of("file", fileName));
        return new FileSystemResource(file);
    }

    // ---- schedule ------------------------------------------------------------------------------------------------

    @Transactional(readOnly = true)
    public BackupScheduleView schedule() {
        return jdbc.getJdbcTemplate().queryForObject("""
                SELECT active, run_time, COALESCE(keep_daily, 14) AS keep_daily, storage_location, notify_on_failure
                  FROM admin.backup_schedule ORDER BY id LIMIT 1
                """, (rs, i) -> {
            LocalTime t = rs.getObject("run_time", LocalTime.class);
            return new BackupScheduleView(rs.getBoolean("active"), String.format("%02d:%02d", t.getHour(), t.getMinute()),
                    rs.getInt("keep_daily"), rs.getString("storage_location"), rs.getBoolean("notify_on_failure"));
        });
    }

    /** FR-58.5. The cron column follows the time so the backup container keeps one source. */
    @Transactional
    public BackupScheduleView saveSchedule(BackupScheduleView in) {
        BackupScheduleView before = schedule();
        LocalTime time = LocalTime.parse(in.time());
        jdbc.update("""
                UPDATE admin.backup_schedule
                   SET active = :enabled, run_time = CAST(:time AS time), cron = :cron, keep_daily = :days,
                       storage_location = :storage, notify_on_failure = :notify, updated_at = now(), updated_by = :me,
                       version = version + 1
                 WHERE id = (SELECT id FROM admin.backup_schedule ORDER BY id LIMIT 1)
                """, new MapSqlParameterSource("enabled", in.enabled()).addValue("time", in.time())
                .addValue("cron", "0 " + time.getMinute() + " " + time.getHour() + " * * *").addValue("days", in.retentionDays())
                .addValue("storage", in.storageLocation()).addValue("notify", in.notifyOnFailure()).addValue("me", CurrentUser.idOrNull()));
        BackupScheduleView after = schedule();
        audit.record("UPDATE", "admin.backup_schedule", null, before, after);
        return after;
    }

    // ---- for the backup container ----------------------------------------------------------------------------------

    @Transactional(readOnly = true)
    public PendingWorkResponse pending() {
        List<PendingWorkResponse.Item> backups = jdbc.getJdbcTemplate().query(
                "SELECT id, code, type FROM admin.backups WHERE status = 'RUNNING' AND type IN ('MANUAL', 'SAFETY') ORDER BY id",
                (rs, i) -> new PendingWorkResponse.Item(rs.getLong("id"), rs.getString("code"), rs.getString("type"), null));
        // A restore waits until its safety backup has finished.
        List<PendingWorkResponse.Item> restores = backups.isEmpty() ? jdbc.getJdbcTemplate().query(
                "SELECT id, code, type, file_name FROM admin.backups WHERE restore_requested_at IS NOT NULL AND restored_at IS NULL "
                        + "AND restore_error IS NULL ORDER BY restore_requested_at",
                (rs, i) -> new PendingWorkResponse.Item(rs.getLong("id"), rs.getString("code"), rs.getString("type"), rs.getString("file_name")))
                : List.of();
        return new PendingWorkResponse(backups, restores);
    }

    /** Result of one dump. A failed scheduled backup notifies the administrators when the schedule asks for it. */
    @Transactional
    public BackupRecordView recordBackupResult(BackupResultRequest in) {
        Long id = in.id();
        if (id == null) {
            id = insertRow("AUTO", null);
        } else {
            BackupRecordView row = get(id);
            if (!"RUNNING".equals(row.status())) {
                throw new ApiException(PlatformErrorCode.INVALID_STATUS, "Backup " + row.code() + " is already " + row.status());
            }
        }
        if ("SUCCESS".equals(in.status()) && (in.fileName() == null || in.fileName().isBlank())) {
            throw new ApiException(PlatformErrorCode.VALIDATION_FAILED, "fileName is required for a successful backup");
        }
        jdbc.update("""
                UPDATE admin.backups SET status = :status, finished_at = now(), file_name = :file, size_bytes = :size, sha256 = :sha,
                       error = :error, updated_at = now(), version = version + 1
                 WHERE id = :id
                """, new MapSqlParameterSource("status", in.status()).addValue("file", in.fileName()).addValue("size", in.sizeBytes())
                .addValue("sha", in.sha256()).addValue("error", in.error()).addValue("id", id));
        BackupRecordView out = get(id);
        audit.record("BACKUP_" + in.status(), "admin.backups", id, null, out);
        if ("FAILED".equals(in.status()) && schedule().notifyOnFailure()) {
            notifications.notifyRoles("job-failed", "Backup " + out.code() + " failed",
                    in.error() == null ? "The backup did not finish." : in.error(), "/admin/backup-config", "admin.backups", id);
        }
        return out;
    }

    @Transactional
    public BackupRecordView recordRestoreResult(Long id, RestoreResultRequest in) {
        BackupRecordView row = get(id);
        if (!row.restorePending()) {
            throw new ApiException(PlatformErrorCode.INVALID_STATUS, "No restore of " + row.code() + " is waiting");
        }
        jdbc.update("UPDATE admin.backups SET restored_at = CASE WHEN :ok THEN now() END, restore_error = CASE WHEN :ok THEN NULL ELSE "
                + "COALESCE(:error, 'Restore failed') END, updated_at = now(), version = version + 1 WHERE id = :id",
                new MapSqlParameterSource("ok", in.success()).addValue("error", in.error()).addValue("id", id));
        audit.record(in.success() ? "RESTORE_DONE" : "RESTORE_FAILED", "admin.backups", id, null, Map.of("success", in.success()));
        if (!in.success()) {
            notifications.notifyRoles("job-failed", "Restore of " + row.code() + " failed",
                    in.error() == null ? "The restore did not finish." : in.error(), "/admin/backup-config", "admin.backups", id);
        }
        return get(id);
    }

    /** Constant-time comparison of the backup container's token. */
    public static boolean tokenMatches(String expected, String given) {
        if (expected == null || expected.isBlank() || given == null) {
            return false;
        }
        return MessageDigest.isEqual(expected.getBytes(java.nio.charset.StandardCharsets.UTF_8),
                given.getBytes(java.nio.charset.StandardCharsets.UTF_8));
    }

    // ---------------------------------------------------------------------------------------------------------

    /** Serialises "is anything running?" checks so two requests cannot both start (FR-58.2). */
    private void lockRegister() {
        jdbc.getJdbcTemplate().execute("LOCK TABLE admin.backups IN SHARE ROW EXCLUSIVE MODE");
    }

    private void refuseWhileBusy() {
        Integer busy = jdbc.getJdbcTemplate().queryForObject("SELECT count(*) FROM admin.backups WHERE status = 'RUNNING' "
                + "OR (restore_requested_at IS NOT NULL AND restored_at IS NULL AND restore_error IS NULL)", Integer.class);
        if (busy != null && busy > 0) {
            throw new ApiException(BackupErrorCode.OPERATION_IN_PROGRESS, "A backup or restore is already running. Try again when it has finished.");
        }
    }

    private Long insertRequest(String type) {
        return insertRow(type, CurrentUser.idOrNull());
    }

    private Long insertRow(String type, Long requestedBy) {
        String code = "BK-" + ZonedDateTime.now(CompanyClock.ZONE).format(CODE_TIME) + "-" + type.charAt(0);
        Long next = jdbc.getJdbcTemplate().queryForObject("SELECT count(*) + 1 FROM admin.backups WHERE code LIKE ?", Long.class, code + "%");
        if (next != null && next > 1) {
            code = code + next;
        }
        return jdbc.queryForObject("""
                INSERT INTO admin.backups (code, type, status, started_at, requested_by, created_by, updated_by)
                VALUES (:code, :type, 'RUNNING', now(), :by, :by, :by) RETURNING id
                """, new MapSqlParameterSource("code", code).addValue("type", type).addValue("by", requestedBy), Long.class);
    }

    private static Instant nextRun(BackupScheduleView schedule) {
        if (!schedule.enabled()) {
            return null;
        }
        ZonedDateTime now = ZonedDateTime.now(CompanyClock.ZONE);
        ZonedDateTime next = now.with(LocalTime.parse(schedule.time()));
        if (!next.isAfter(now)) {
            next = next.plusDays(1);
        }
        return next.toInstant();
    }

    private static Instant instant(Object value) {
        if (value instanceof Timestamp t) {
            return t.toInstant();
        }
        if (value instanceof java.time.OffsetDateTime o) {
            return o.toInstant();
        }
        return value instanceof Instant i ? i : null;
    }

    private static BackupRecordView view(ResultSet rs) throws SQLException {
        Timestamp created = rs.getTimestamp("created_at");
        Timestamp finished = rs.getTimestamp("finished_at");
        Timestamp restored = rs.getTimestamp("restored_at");
        boolean pending = rs.getTimestamp("restore_requested_at") != null && restored == null && rs.getString("restore_error") == null;
        Long size = rs.getObject("size_bytes", Long.class);
        return new BackupRecordView(rs.getLong("id"), rs.getString("code"), created == null ? null : created.toInstant(),
                rs.getString("type"), rs.getString("status"), size, rs.getString("created_by_name"),
                rs.getString("error"), finished == null ? null : finished.toInstant(), pending,
                restored == null ? null : restored.toInstant());
    }
}
