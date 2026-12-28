package lk.timbertrack.admin.fr57_master_data.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import lk.timbertrack.admin.fr57_master_data.api.dto.GradeInput;
import lk.timbertrack.admin.fr57_master_data.api.dto.GradeRule;
import lk.timbertrack.admin.fr57_master_data.api.dto.GradeRulesInput;
import lk.timbertrack.admin.fr57_master_data.api.dto.GradeRulesView;
import lk.timbertrack.admin.fr57_master_data.api.dto.GradeView;
import lk.timbertrack.businessrules.br07_maker_checker.MakerCheckerRule;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.error.ApiException;
import lk.timbertrack.core.error.NotFoundException;
import lk.timbertrack.core.error.PlatformErrorCode;
import lk.timbertrack.core.security.CurrentUser;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** FR-57 grades and grade rules. New limits apply only after a second person approves them (BR-07). */
@Service
public class GradeService {

    private static final String GRADES = "admin.grades";
    private static final String RULES = "admin.grade_rule_sets";
    private static final String SAWN = "SAWN_TIMBER";

    private static final String RULE_SETS = """
            SELECT r.id, r.rules::text AS rules, r.created_by, c.full_name AS submitted_by, r.created_at,
                   d.full_name AS approved_by, r.decided_at
              FROM admin.grade_rule_sets r
              LEFT JOIN auth.users c ON c.id = r.created_by
              LEFT JOIN auth.users d ON d.id = r.decided_by
            """;

    private static final TypeReference<List<GradeRule>> RULE_LIST = new TypeReference<>() {
    };

    private final JdbcTemplate jdbc;
    private final ObjectMapper json;
    private final AuditService audit;

    public GradeService(JdbcTemplate jdbc, ObjectMapper json, AuditService audit) {
        this.jdbc = jdbc;
        this.json = json;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public List<GradeView> list() {
        Map<String, BigDecimal> factors = current().rules().stream().filter(r -> r.priceFactor() != null)
                .collect(Collectors.toMap(GradeRule::grade, GradeRule::priceFactor));
        return jdbc.query("SELECT * FROM admin.grades ORDER BY (applies_to <> 'SAWN_TIMBER'), sort_order, id",
                (rs, i) -> grade(rs, factors));
    }

    @Transactional
    public GradeView create(GradeInput in) {
        String code = in.code().trim().toUpperCase(Locale.ROOT);
        Integer same = jdbc.queryForObject("SELECT count(*) FROM admin.grades WHERE lower(code) = lower(?)", Integer.class, code);
        if (same != null && same > 0) {
            throw new ApiException(MasterDataErrorCode.DUPLICATE_CODE, "Grade code " + code + " is already used (codes are never reused)");
        }
        Long me = CurrentUser.requireId();
        // New grades go after the others of their kind, before the reject grade (90).
        Long id = jdbc.queryForObject("""
                INSERT INTO admin.grades (code, name, applies_to, description, sort_order, created_by, updated_by)
                VALUES (?, ?, ?, ?, (SELECT COALESCE(max(sort_order), 0) + 1 FROM admin.grades WHERE sort_order < 90), ?, ?)
                RETURNING id
                """, Long.class, code, in.name().trim(), in.appliesTo(), blankToNull(in.description()), me, me);
        GradeView created = get(id);
        audit.record("CREATE", GRADES, id, null, created);
        return created;
    }

    @Transactional
    public GradeView update(long id, GradeInput in) {
        GradeView before = get(id);
        if (!before.code().equalsIgnoreCase(in.code().trim()) || !before.appliesTo().equals(in.appliesTo())) {
            throw new ApiException(PlatformErrorCode.VALIDATION_FAILED, "A grade's code and what it applies to cannot change");
        }
        if (in.version() != null && in.version() != before.version()) {
            throw new ApiException(PlatformErrorCode.VERSION_CONFLICT, "This grade was changed by someone else. Reload it and try again.");
        }
        jdbc.update("""
                UPDATE admin.grades SET name = ?, description = ?, active = ?, version = version + 1, updated_at = now(), updated_by = ?
                 WHERE id = ?
                """, in.name().trim(), blankToNull(in.description()), in.active() == null ? before.active() : in.active(),
                CurrentUser.requireId(), id);
        GradeView after = get(id);
        audit.record("UPDATE", GRADES, id, before, after);
        return after;
    }

    @Transactional(readOnly = true)
    public GradeRulesView rules() {
        return new GradeRulesView(current(), pending());
    }

    @Transactional
    public GradeRulesView submit(GradeRulesInput in) {
        if (pending() != null) {
            throw new ApiException(MasterDataErrorCode.APPROVAL_PENDING, "A change is already waiting for approval");
        }
        List<String> sawn = jdbc.queryForList("SELECT code FROM admin.grades WHERE active AND applies_to = ?", String.class, SAWN);
        Set<String> listed = in.rules().stream().map(GradeRule::grade).collect(Collectors.toSet());
        if (listed.size() != in.rules().size() || !listed.equals(Set.copyOf(sawn))) {
            throw new ApiException(MasterDataErrorCode.GRADE_RULES, "Give the limits of every active sawn timber grade once: "
                    + String.join(", ", sawn.stream().sorted().toList()));
        }
        Long me = CurrentUser.requireId();
        Long id = jdbc.queryForObject("INSERT INTO admin.grade_rule_sets (rules, created_by, updated_by) VALUES (?::jsonb, ?, ?) RETURNING id",
                Long.class, write(in.rules()), me, me);
        audit.record("CREATE", RULES, id, current().rules(), in.rules());
        return rules();
    }

    @Transactional
    public GradeRulesView approve(long id) {
        Long creator = lockPending(id);
        Long me = CurrentUser.requireId();
        MakerCheckerRule.check(creator, me);
        decide(id, "APPROVED", null, me);
        audit.record("APPROVE", RULES, id, Map.of("status", "PENDING"), Map.of("status", "APPROVED"));
        return rules();
    }

    /** Refuses waiting limits; the person who submitted them may also use this to withdraw them. */
    @Transactional
    public GradeRulesView reject(long id, String reason) {
        lockPending(id);
        decide(id, "REJECTED", reason.trim(), CurrentUser.requireId());
        audit.record("REJECT", RULES, id, Map.of("status", "PENDING"), Map.of("status", "REJECTED", "reason", reason.trim()));
        return rules();
    }

    private void decide(long id, String status, String note, Long me) {
        jdbc.update("""
                UPDATE admin.grade_rule_sets SET status = ?, decision_note = ?, decided_by = ?, decided_at = now(), updated_at = now(),
                       updated_by = ?, version = version + 1
                 WHERE id = ?
                """, status, note, me, me, id);
    }

    private Long lockPending(long id) {
        List<Map<String, Object>> rows = jdbc.queryForList("SELECT status, created_by FROM admin.grade_rule_sets WHERE id = ? FOR UPDATE", id);
        if (rows.isEmpty()) {
            throw new NotFoundException(RULES, id);
        }
        if (!"PENDING".equals(rows.get(0).get("status"))) {
            throw new ApiException(PlatformErrorCode.INVALID_STATUS, "This change has already been decided");
        }
        Number creator = (Number) rows.get(0).get("created_by");
        return creator == null ? null : creator.longValue();
    }

    private GradeRulesView.RuleSet current() {
        return jdbc.query(RULE_SETS + " WHERE r.status = 'APPROVED' ORDER BY r.decided_at DESC, r.id DESC LIMIT 1", (rs, i) -> ruleSet(rs))
                .stream().findFirst()
                .orElseGet(() -> new GradeRulesView.RuleSet(0, List.of(), null, null, null, null, false));
    }

    private GradeRulesView.RuleSet pending() {
        return jdbc.query(RULE_SETS + " WHERE r.status = 'PENDING'", (rs, i) -> ruleSet(rs)).stream().findFirst().orElse(null);
    }

    private GradeRulesView.RuleSet ruleSet(ResultSet rs) throws SQLException {
        Long creator = rs.getObject("created_by", Long.class);
        Timestamp submitted = rs.getTimestamp("created_at");
        Timestamp decided = rs.getTimestamp("decided_at");
        return new GradeRulesView.RuleSet(rs.getLong("id"), read(rs.getString("rules")), rs.getString("submitted_by"),
                submitted.toInstant(), rs.getString("approved_by"), decided == null ? null : decided.toInstant(),
                creator != null && Objects.equals(creator, CurrentUser.idOrNull()));
    }

    private GradeView get(long id) {
        Map<String, BigDecimal> factors = current().rules().stream().filter(r -> r.priceFactor() != null)
                .collect(Collectors.toMap(GradeRule::grade, GradeRule::priceFactor));
        return jdbc.query("SELECT * FROM admin.grades WHERE id = ?", (rs, i) -> grade(rs, factors), id).stream().findFirst()
                .orElseThrow(() -> new NotFoundException(GRADES, id));
    }

    private static GradeView grade(ResultSet rs, Map<String, BigDecimal> factors) throws SQLException {
        String code = rs.getString("code");
        return new GradeView(rs.getLong("id"), code, rs.getString("name"), rs.getString("applies_to"), rs.getString("description"),
                factors.get(code), rs.getBoolean("active"), rs.getLong("version"));
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private List<GradeRule> read(String value) {
        try {
            return json.readValue(value, RULE_LIST);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException(e);
        }
    }

    private String write(List<GradeRule> rules) {
        try {
            return json.writeValueAsString(rules);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException(e);
        }
    }
}
