package lk.timbertrack.admin.fr58_backup_config.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import lk.timbertrack.admin.fr58_backup_config.api.dto.SettingsResponse;
import lk.timbertrack.businessrules.br10_entry_deadline.EntryDeadlineRule;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.error.ApiException;
import lk.timbertrack.core.error.NotFoundException;
import lk.timbertrack.core.error.PlatformErrorCode;
import lk.timbertrack.core.security.Action;
import lk.timbertrack.core.security.Area;
import lk.timbertrack.core.security.CurrentUser;
import lk.timbertrack.core.security.Permissions;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * FR-58.6 system settings: one JSON document per section (general, security, entry, transport, notifications,
 * files, backup, company). "general" is read by every signed-in user (company name and date format on every page);
 * the other sections need USERS_SETTINGS.READ. Other modules read typed values through the getters at the end
 * (SDD SettingsFacade: entry deadline days for BR-10, transport tolerance for BR-11).
 */
@Service
public class SettingsService {

    /** Sections every signed-in user may read. */
    private static final Set<String> PUBLIC_SECTIONS = Set.of("general");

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

    /** GET /settings/{section}: the section's values only, the shape the frontend reads. */
    @Transactional(readOnly = true)
    public JsonNode values(String section) {
        if (!PUBLIC_SECTIONS.contains(section) && !can(Area.USERS_SETTINGS, Action.READ)) {
            throw new ApiException(PlatformErrorCode.FORBIDDEN, "You do not have permission for this action");
        }
        return get(section).values();
    }

    /**
     * PUT /settings/{section}. The body is either the section's values (the frontend sends this) or
     * {"values": {...}, "version": n} for an optimistic-lock save. Known sections are validated.
     */
    @Transactional
    public JsonNode save(String section, JsonNode body) {
        SettingsResponse before = get(section);
        JsonNode values = body;
        Long version = null;
        if (body != null && body.size() == 2 && body.has("values") && body.get("values").isObject() && body.has("version")) {
            values = body.get("values");
            version = body.get("version").asLong();
        }
        if (values == null || !values.isObject()) {
            throw new ApiException(PlatformErrorCode.VALIDATION_FAILED, "The settings must be a JSON object");
        }
        validate(section, (ObjectNode) values);
        int changed = jdbc.update("""
                UPDATE admin.system_settings
                   SET "values" = CAST(? AS jsonb), version = version + 1, updated_by = ?, updated_at = now()
                 WHERE section = ? AND (CAST(? AS bigint) IS NULL OR version = CAST(? AS bigint))
                """, write(values), CurrentUser.idOrNull(), section, version, version);
        if (changed == 0) {
            throw new ApiException(PlatformErrorCode.VERSION_CONFLICT, "Someone else saved these settings first. Reload and try again.");
        }
        SettingsResponse after = get(section);
        audit.record("UPDATE", "admin.system_settings", null, before, after);
        return after.values();
    }

    // ---- validation per section --------------------------------------------------------------------------------

    private static void validate(String section, ObjectNode v) {
        List<String> errors = new ArrayList<>();
        switch (section) {
            case "general" -> {
                text(v, "companyName", 1, 200, errors);
                text(v, "currency", 3, 3, errors);
                text(v, "dateFormat", 6, 20, errors);
                text(v, "timeZone", 3, 60, errors);
                if (v.hasNonNull("timeZone")) {
                    try {
                        ZoneId.of(v.get("timeZone").asText());
                    } catch (RuntimeException ex) {
                        errors.add("timeZone is not a known time zone");
                    }
                }
                oneOf(v, "lengthUnit", Set.of("m", "ft"), errors);
                oneOf(v, "language", Set.of("en", "si", "ta"), errors);
                number(v, "fiscalYearStartMonth", 1, 12, errors);
            }
            case "security" -> {
                number(v, "sessionTimeoutMinutes", 5, 480, errors);
                number(v, "maxFailedLogins", 3, 20, errors);
                number(v, "lockoutMinutes", 1, 1440, errors);
                number(v, "passwordMinLength", 8, 128, errors);
                number(v, "passwordExpiryDays", 0, 3650, errors);
                number(v, "passwordHistoryCount", 0, 24, errors);
                for (String flag : List.of("requireUppercase", "requireNumber", "requireSpecialChar", "mfaForAdmins", "mfaForAll")) {
                    if (!v.has(flag) || !v.get(flag).isBoolean()) {
                        errors.add(flag + " must be true or false");
                    }
                }
                if (v.has("mfaForAdmins") && !v.get("mfaForAdmins").asBoolean(true)) {
                    errors.add("mfaForAdmins cannot be switched off (SEC-05)");
                }
            }
            case "entry" -> number(v, "deadlineDays", 0, 60, errors);
            case "transport" -> {
                if (!v.hasNonNull("tolerancePct") || !v.get("tolerancePct").isNumber() || v.get("tolerancePct").asDouble() < 0
                        || v.get("tolerancePct").asDouble() > 25) {
                    errors.add("tolerancePct must be a number from 0 to 25");
                }
            }
            default -> {
                // Other sections are stored as sent.
            }
        }
        if (!errors.isEmpty()) {
            throw new ApiException(PlatformErrorCode.VALIDATION_FAILED, String.join("; ", errors));
        }
    }

    private static void text(ObjectNode v, String field, int min, int max, List<String> errors) {
        String s = v.hasNonNull(field) ? v.get(field).asText().trim() : "";
        if (s.length() < min || s.length() > max) {
            errors.add(field + " must be " + min + " to " + max + " characters");
        }
    }

    private static void number(ObjectNode v, String field, int min, int max, List<String> errors) {
        if (!v.hasNonNull(field) || !v.get(field).canConvertToInt() || v.get(field).asInt() < min || v.get(field).asInt() > max) {
            errors.add(field + " must be a whole number from " + min + " to " + max);
        }
    }

    private static void oneOf(ObjectNode v, String field, Set<String> allowed, List<String> errors) {
        if (!v.hasNonNull(field) || !allowed.contains(v.get(field).asText())) {
            errors.add(field + " must be one of " + String.join(", ", allowed));
        }
    }

    // ---- typed values for other modules --------------------------------------------------------------------------

    /** BR-10: days after the event in which felling and log records may still be entered (default 3). */
    @Transactional(readOnly = true)
    public int entryDeadlineDays() {
        Integer days = jdbc.queryForObject("SELECT (\"values\"->>'deadlineDays')::int FROM admin.system_settings WHERE section = 'entry'",
                Integer.class);
        return days == null ? EntryDeadlineRule.DEFAULT_DEADLINE_DAYS : days;
    }

    /** BR-11: allowed loaded-versus-received difference in percent (default 2). */
    @Transactional(readOnly = true)
    public BigDecimal transportTolerancePct() {
        BigDecimal pct = jdbc.queryForObject("SELECT (\"values\"->>'tolerancePct')::numeric FROM admin.system_settings WHERE section = 'transport'",
                BigDecimal.class);
        return pct == null ? new BigDecimal("2.0") : pct;
    }

    /** The company name for documents (delivery notes, invoices, reports). */
    @Transactional(readOnly = true)
    public String companyName() {
        String name = jdbc.queryForObject("SELECT \"values\"->>'companyName' FROM admin.system_settings WHERE section = 'general'", String.class);
        return name == null || name.isBlank() ? "TimberTrack" : name;
    }

    // ---------------------------------------------------------------------------------------------------------

    private static boolean can(Area area, Action action) {
        String wanted = Permissions.authority(area, action);
        return CurrentUser.get().map(u -> u.getAuthorities().stream().map(GrantedAuthority::getAuthority).anyMatch(wanted::equals))
                .orElse(false);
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
