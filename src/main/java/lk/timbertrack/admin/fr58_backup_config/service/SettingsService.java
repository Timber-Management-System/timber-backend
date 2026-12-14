package lk.timbertrack.admin.fr58_backup_config.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lk.timbertrack.admin.fr58_backup_config.api.dto.SettingsResponse;
import lk.timbertrack.admin.fr58_backup_config.api.dto.SettingsUpdateRequest;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.error.ApiException;
import lk.timbertrack.core.error.NotFoundException;
import lk.timbertrack.core.error.PlatformErrorCode;
import lk.timbertrack.core.security.CurrentUser;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** FR-58 system settings: one JSON document per section, with optimistic locking on version. */
@Service
public class SettingsService {

    private final JdbcTemplate jdbc;
    private final ObjectMapper objectMapper;
    private final AuditService audit;

    public SettingsService(JdbcTemplate jdbc, ObjectMapper objectMapper, AuditService audit) {
        this.jdbc = jdbc;
        this.objectMapper = objectMapper;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public List<SettingsResponse> list() {
        return jdbc.query("SELECT section, \"values\"::text AS v, version, updated_at FROM admin.system_settings ORDER BY section", this::map);
    }

    @Transactional(readOnly = true)
    public SettingsResponse get(String section) {
        List<SettingsResponse> rows = jdbc.query(
                "SELECT section, \"values\"::text AS v, version, updated_at FROM admin.system_settings WHERE section = ?", this::map, section);
        if (rows.isEmpty()) {
            throw new NotFoundException("settings section", section);
        }
        return rows.get(0);
    }

    @Transactional
    public SettingsResponse update(String section, SettingsUpdateRequest body) {
        SettingsResponse before = get(section);
        // TODO(FR-58): validate the JSON for each section (for example security.passwordMinLength >= 12).
        int changed = jdbc.update("""
                UPDATE admin.system_settings
                   SET "values" = CAST(? AS jsonb), version = version + 1, updated_by = ?, updated_at = now()
                 WHERE section = ? AND version = ?
                """, write(body.values()), CurrentUser.idOrNull(), section, body.version());
        if (changed == 0) {
            throw new ApiException(PlatformErrorCode.VERSION_CONFLICT, "Someone else saved these settings first. Reload and try again.");
        }
        SettingsResponse after = get(section);
        audit.record("UPDATE", "admin.system_settings", null, before, after);
        return after;
    }

    private SettingsResponse map(ResultSet rs, int row) throws SQLException {
        Timestamp at = rs.getTimestamp("updated_at");
        try {
            return new SettingsResponse(rs.getString("section"), objectMapper.readTree(rs.getString("v")), rs.getLong("version"),
                    at == null ? null : at.toInstant());
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Stored settings are not valid JSON", ex);
        }
    }

    private String write(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException ex) {
            throw new ApiException(PlatformErrorCode.VALIDATION_FAILED, "values must be JSON");
        }
    }
}
