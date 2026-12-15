package lk.timbertrack.admin.fr03_audit_log.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import lk.timbertrack.admin.fr03_audit_log.api.dto.AuditEntryResponse;
import lk.timbertrack.admin.fr03_audit_log.api.dto.AuditEntryResponse.AuditChange;
import lk.timbertrack.admin.fr03_audit_log.api.dto.AuditLogFilter;
import lk.timbertrack.admin.fr03_audit_log.api.dto.AuditSummaryResponse;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.error.ApiException;
import lk.timbertrack.core.error.NotFoundException;
import lk.timbertrack.core.error.PlatformErrorCode;
import lk.timbertrack.core.web.PageQuery;
import lk.timbertrack.core.web.PageResponse;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * FR-03 Audit log: reads admin.audit_log for the screen, the summary cards and the CSV export.
 * Rows are written only by {@link AuditService}; the table is append-only (trigger, grants), so there is no
 * create, update or delete here (FR-03.2, BR-09).
 */
@Service
public class AuditLogQueryService {

    /** FR-03.4: the export never returns more than this many rows. */
    public static final int EXPORT_LIMIT = 50_000;

    /** Screen module (filter value) for each database schema. */
    static final Map<String, String> MODULE_OF_SCHEMA = Map.ofEntries(
            Map.entry("auth", "Users"),
            Map.entry("admin", "System"),
            Map.entry("licence", "Permits"),
            Map.entry("site", "Felling"),
            Map.entry("felling", "Felling"),
            Map.entry("transport", "Transport"),
            Map.entry("sawmill", "Production"),
            Map.entry("inventory", "Inventory"),
            Map.entry("sales", "Sales"),
            Map.entry("procurement", "Procurement"),
            Map.entry("finance", "Finance"),
            Map.entry("reporting", "Reports"));

    /** Stored actions grouped into the five screen actions. Everything else counts as UPDATE. */
    private static final String CATEGORY = """
            CASE WHEN a.action = 'CREATE' THEN 'CREATE'
                 WHEN a.action IN ('APPROVE', 'REJECT', 'VERIFY', 'DECISION') THEN 'APPROVE'
                 WHEN a.action IN ('VOID', 'CANCEL', 'DEACTIVATE', 'ARCHIVE', 'WRITE_OFF', 'REVOKE') THEN 'DELETE'
                 WHEN a.action IN ('LOGIN', 'LOGIN_FAILED', 'LOGOUT') THEN 'LOGIN'
                 ELSE 'UPDATE' END""";

    /**
     * A business code for the record (permitNo, quoteNo, customerCode ...): taken from this row's values, or else
     * from the newest create/update row of the same record, because status changes only store the status.
     */
    private static final String FROM = """
            FROM admin.audit_log a
            LEFT JOIN auth.users u
                   ON u.id = COALESCE(a.user_id, CASE WHEN a.entity_type = 'auth.users' AND a.action LIKE 'LOGIN%' THEN a.entity_id END)
            LEFT JOIN LATERAL (
                SELECT kv.value AS code
                  FROM admin.audit_log s
                 CROSS JOIN LATERAL jsonb_each_text(
                       CASE WHEN jsonb_typeof(COALESCE(s.new_value, s.old_value)) = 'object'
                            THEN COALESCE(s.new_value, s.old_value) ELSE '{}'::jsonb END) kv
                 WHERE s.entity_type = a.entity_type AND s.entity_id = a.entity_id
                   AND (s.id = a.id OR s.action IN ('CREATE', 'UPDATE'))
                   AND (kv.key ~ '(No|Code)$' OR kv.key IN ('email', 'employeeId', 'code'))
                   AND kv.value <> ''
                 ORDER BY (s.id = a.id) DESC, s.id DESC, (kv.key ~ '(No|Code)$') DESC, kv.key
                 LIMIT 1) rc ON true
            """;

    private static final String COLUMNS = """
            SELECT a.id, a.at, host(a.ip) AS ip, a.action, a.entity_type, a.entity_id,
                   a.old_value::text AS old_value, a.new_value::text AS new_value,
                   u.full_name AS user_name,
                   (SELECT string_agg(r.name, ', ' ORDER BY r.name)
                      FROM auth.user_roles ur JOIN auth.roles r ON r.id = ur.role_id
                     WHERE ur.user_id = u.id) AS user_role,
                   COALESCE(rc.code, a.entity_id::text) AS record_id,
            """ + CATEGORY + " AS category\n";

    /** Bookkeeping columns that are not shown as field changes. */
    private static final Set<String> HIDDEN = Set.of("id", "version", "createdAt", "createdBy", "updatedAt", "updatedBy",
            "reason", "passwordHash", "secretEnc", "tokenHash");

    private static final String[] CSV_COLUMNS = {"Timestamp (UTC)", "User", "Role", "IP address", "Module", "Action",
        "Record type", "Record ID", "Summary", "Reason", "Changes"};

    private final NamedParameterJdbcTemplate jdbc;
    private final ObjectMapper objectMapper;
    private final AuditService audit;

    public AuditLogQueryService(NamedParameterJdbcTemplate jdbc, ObjectMapper objectMapper, AuditService audit) {
        this.jdbc = jdbc;
        this.objectMapper = objectMapper;
        this.audit = audit;
    }

    /** FR-03.3: newest first, 1-based paging (max 100). */
    @Transactional(readOnly = true)
    public PageResponse<AuditEntryResponse> search(AuditLogFilter filter, PageQuery page) {
        MapSqlParameterSource params = new MapSqlParameterSource();
        String where = where(filter, params);
        Long total = jdbc.queryForObject("SELECT count(*) " + FROM + where, params, Long.class);
        params.addValue("limit", page.size()).addValue("offset", (long) page.pageIndex() * page.size());
        List<AuditEntryResponse> rows = jdbc.query(COLUMNS + FROM + where + " ORDER BY a.at DESC, a.id DESC LIMIT :limit OFFSET :offset",
                params, (rs, i) -> toEntry(rs));
        return new PageResponse<>(rows, page.pageNumber(), page.size(), total == null ? 0 : total);
    }

    @Transactional(readOnly = true)
    public AuditEntryResponse get(Long id) {
        MapSqlParameterSource params = new MapSqlParameterSource("id", id);
        return jdbc.query(COLUMNS + FROM + " WHERE a.id = :id", params, (rs, i) -> toEntry(rs)).stream().findFirst()
                .orElseThrow(() -> new NotFoundException("admin.audit_log", id));
    }

    /** FR-03.5: events, distinct users, updates and approvals for the filter. */
    @Transactional(readOnly = true)
    public AuditSummaryResponse summary(AuditLogFilter filter) {
        MapSqlParameterSource params = new MapSqlParameterSource();
        String where = where(filter, params);
        return jdbc.queryForObject("SELECT count(*) AS events, count(DISTINCT u.id) AS users, "
                + "count(*) FILTER (WHERE (" + CATEGORY + ") = 'UPDATE') AS updates, "
                + "count(*) FILTER (WHERE (" + CATEGORY + ") = 'APPROVE') AS approvals " + FROM + where, params,
                (rs, i) -> new AuditSummaryResponse(rs.getLong("events"), rs.getLong("users"), rs.getLong("updates"),
                        rs.getLong("approvals")));
    }

    /**
     * FR-03.4: every matching entry as CSV (UTF-8 with BOM, newest first, at most {@link #EXPORT_LIMIT} rows,
     * formula cells escaped). The export itself is audited.
     */
    @Transactional
    public byte[] exportCsv(AuditLogFilter filter) {
        MapSqlParameterSource params = new MapSqlParameterSource().addValue("limit", EXPORT_LIMIT);
        String where = where(filter, params);
        List<AuditEntryResponse> rows = jdbc.query(COLUMNS + FROM + where + " ORDER BY a.at DESC, a.id DESC LIMIT :limit",
                params, (rs, i) -> toEntry(rs));
        StringBuilder csv = new StringBuilder("﻿").append(csvLine(List.of(CSV_COLUMNS)));
        for (AuditEntryResponse e : rows) {
            List<String> changes = e.changes().stream()
                    .map(c -> c.field() + ": " + dash(c.oldValue()) + " → " + dash(c.newValue())).toList();
            csv.append(csvLine(java.util.Arrays.asList(String.valueOf(e.createdAt()), e.userName(), e.userRole(), e.ipAddress(),
                    e.module(), e.action(), e.recordType(), e.recordId(), e.summary(), e.reason(), String.join("; ", changes))));
        }
        Map<String, Object> exported = new LinkedHashMap<>();
        exported.put("filter", filter);
        exported.put("rows", rows.size());
        audit.record("EXPORT", "admin.audit_log", null, null, exported);
        return csv.toString().getBytes(StandardCharsets.UTF_8);
    }

    // ---------------------------------------------------------------------------------------------------------

    private static String where(AuditLogFilter f, MapSqlParameterSource params) {
        List<String> parts = new ArrayList<>();
        if (f.dateFrom() != null && f.dateTo() != null && f.dateTo().isBefore(f.dateFrom())) {
            throw new ApiException(PlatformErrorCode.VALIDATION_FAILED, "dateTo must not be before dateFrom");
        }
        if (f.dateFrom() != null) {
            parts.add("a.at >= (CAST(:dateFrom AS date))::timestamp AT TIME ZONE 'Asia/Colombo'");
            params.addValue("dateFrom", f.dateFrom());
        }
        if (f.dateTo() != null) {
            parts.add("a.at < (CAST(:dateTo AS date) + 1)::timestamp AT TIME ZONE 'Asia/Colombo'");
            params.addValue("dateTo", f.dateTo());
        }
        if (hasText(f.user())) {
            parts.add("u.full_name ILIKE :user");
            params.addValue("user", like(f.user()));
        }
        if (hasText(f.module())) {
            List<String> schemas = MODULE_OF_SCHEMA.entrySet().stream()
                    .filter(e -> e.getValue().equalsIgnoreCase(f.module().trim())).map(Map.Entry::getKey).toList();
            if (schemas.isEmpty()) {
                parts.add("false");
            } else {
                parts.add("split_part(a.entity_type, '.', 1) IN (:schemas)");
                params.addValue("schemas", schemas);
            }
        }
        if (hasText(f.action())) {
            parts.add("(" + CATEGORY + ") = :action");
            params.addValue("action", f.action().trim().toUpperCase(Locale.ROOT));
        }
        if (hasText(f.recordId())) {
            parts.add("COALESCE(rc.code, a.entity_id::text) ILIKE :recordId");
            params.addValue("recordId", like(f.recordId()));
        }
        if (hasText(f.q())) {
            parts.add("(u.full_name ILIKE :q OR COALESCE(rc.code, a.entity_id::text) ILIKE :q OR a.action ILIKE :q "
                    + "OR a.entity_type ILIKE :q OR a.new_value::text ILIKE :q)");
            params.addValue("q", like(f.q()));
        }
        return parts.isEmpty() ? "" : " WHERE " + String.join(" AND ", parts);
    }

    private AuditEntryResponse toEntry(ResultSet rs) throws SQLException {
        String entityType = rs.getString("entity_type");
        String action = rs.getString("action");
        JsonNode oldValue = read(rs.getString("old_value"));
        JsonNode newValue = read(rs.getString("new_value"));
        String recordType = recordType(entityType);
        String recordId = rs.getString("record_id");
        List<AuditChange> changes = "CREATE".equals(action) ? List.of() : changes(oldValue, newValue);
        Timestamp at = rs.getTimestamp("at");
        return new AuditEntryResponse(
                rs.getLong("id"),
                at == null ? null : at.toInstant(),
                rs.getString("user_name") == null ? "System" : rs.getString("user_name"),
                rs.getString("user_role") == null ? "" : rs.getString("user_role"),
                rs.getString("ip"),
                module(entityType),
                recordType,
                recordId,
                rs.getString("category"),
                action,
                summary(action, recordType, recordId, changes),
                changes,
                text(newValue, "reason"));
    }

    static String module(String entityType) {
        if (entityType == null) {
            return "System";
        }
        return MODULE_OF_SCHEMA.getOrDefault(entityType.split("\\.", 2)[0], "System");
    }

    /** licence.felling_permits → "Felling permit". */
    static String recordType(String entityType) {
        if (entityType == null) {
            return null;
        }
        String table = entityType.contains(".") ? entityType.substring(entityType.indexOf('.') + 1) : entityType;
        String[] words = table.split("_");
        String last = words[words.length - 1];
        if (last.endsWith("ies")) {
            last = last.substring(0, last.length() - 3) + "y";
        } else if (last.endsWith("ses") || last.endsWith("xes")) {
            last = last.substring(0, last.length() - 2);
        } else if (last.endsWith("s") && !last.endsWith("ss")) {
            last = last.substring(0, last.length() - 1);
        }
        words[words.length - 1] = last;
        String text = String.join(" ", words);
        return Character.toUpperCase(text.charAt(0)) + text.substring(1);
    }

    /** Field-by-field difference between the old and the new values. */
    static List<AuditChange> changes(JsonNode oldValue, JsonNode newValue) {
        Set<String> fields = new LinkedHashSet<>();
        if (oldValue != null && oldValue.isObject()) {
            oldValue.fieldNames().forEachRemaining(fields::add);
        }
        if (newValue != null && newValue.isObject()) {
            newValue.fieldNames().forEachRemaining(fields::add);
        }
        List<AuditChange> out = new ArrayList<>();
        for (String field : fields) {
            if (HIDDEN.contains(field)) {
                continue;
            }
            String before = text(oldValue, field);
            String after = text(newValue, field);
            if (!java.util.Objects.equals(before, after)) {
                out.add(new AuditChange(label(field), before, after));
            }
        }
        return out;
    }

    static String summary(String action, String recordType, String recordId, List<AuditChange> changes) {
        String what = (recordType == null ? "record" : recordType.toLowerCase(Locale.ROOT)) + (recordId == null ? "" : " " + recordId);
        if ("CREATE".equals(action)) {
            return "Created " + what;
        }
        if ("UPDATE".equals(action)) {
            if (changes.isEmpty()) {
                return "Saved " + what + " (no field changed)";
            }
            if (changes.size() == 1) {
                AuditChange c = changes.get(0);
                return c.field() + " changed " + dash(c.oldValue()) + " → " + dash(c.newValue());
            }
            return changes.size() + " fields changed: " + String.join(", ", changes.stream().map(AuditChange::field).toList());
        }
        String verb = label(action == null ? "change" : action.toLowerCase(Locale.ROOT));
        AuditChange status = changes.stream().filter(c -> "Status".equals(c.field())).findFirst().orElse(null);
        if (status != null) {
            return verb + " " + what + ": " + dash(status.oldValue()) + " → " + dash(status.newValue());
        }
        return verb + " " + what;
    }

    /** permitNo → "Permit no", total_quota_m3 / totalQuotaM3 → "Total quota m3". */
    static String label(String field) {
        String spaced = field.replace('_', ' ').replaceAll("([a-z0-9])([A-Z])", "$1 $2").toLowerCase(Locale.ROOT).trim();
        return spaced.isEmpty() ? field : Character.toUpperCase(spaced.charAt(0)) + spaced.substring(1);
    }

    private JsonNode read(String json) {
        if (json == null) {
            return null;
        }
        try {
            return objectMapper.readTree(json);
        } catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
    }

    private static String text(JsonNode node, String field) {
        if (node == null || !node.isObject() || !node.has(field) || node.get(field).isNull()) {
            return null;
        }
        JsonNode v = node.get(field);
        return v.isValueNode() ? v.asText() : v.toString();
    }

    private static String csvLine(List<String> cells) {
        StringBuilder line = new StringBuilder();
        for (int i = 0; i < cells.size(); i++) {
            if (i > 0) {
                line.append(',');
            }
            line.append(csvCell(cells.get(i)));
        }
        return line.append("\r\n").toString();
    }

    /** SEC-16: cells starting with = + - @ get a leading quote so spreadsheets do not run them. */
    static String csvCell(String value) {
        String text = value == null ? "" : value;
        if (!text.isEmpty() && "=+-@".indexOf(text.charAt(0)) >= 0) {
            text = "'" + text;
        }
        if (text.contains(",") || text.contains("\"") || text.contains("\n") || text.contains("\r")) {
            text = "\"" + text.replace("\"", "\"\"") + "\"";
        }
        return text;
    }

    private static String dash(String value) {
        return value == null ? "-" : value;
    }

    private static boolean hasText(String s) {
        return s != null && !s.isBlank();
    }

    private static String like(String s) {
        return "%" + s.trim().replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%";
    }
}
