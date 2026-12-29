package lk.timbertrack.admin.fr57_master_data.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import lk.timbertrack.admin.fr57_master_data.api.dto.GradeRule;
import lk.timbertrack.admin.fr57_master_data.api.dto.GradeRulesView;
import lk.timbertrack.admin.fr57_master_data.api.dto.MasterDataChange;
import lk.timbertrack.admin.fr57_master_data.api.dto.MasterDataHistoryRow;
import lk.timbertrack.admin.fr57_master_data.api.dto.TaxRateView;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** FR-57 changes and approvals (S-22.8): what waits for a second person, and the audit trail of the lists. */
@Service
public class MasterDataChangeService {

    /** The audit entity types that are master data (storage locations and the register belong to FR-30 and FR-13). */
    private static final List<String> LISTS = List.of("admin.species", "admin.grades", "admin.grade_rule_sets", "admin.units",
            "admin.product_sizes", "admin.reason_codes", "admin.tax_rates", "admin.volume_settings", "inventory.locations",
            "site.protected_species", "finance.margin_settings");

    private static final Set<String> IGNORED = Set.of("id", "version", "createdAt", "updatedAt", "createdBy", "updatedBy", "usage",
            "usedThisYear", "mine", "base", "baseSymbol", "volumeM3", "unitSymbol", "lockedSince");

    private static final int MAX_DIFFERENCES = 5;

    private final JdbcTemplate jdbc;
    private final ObjectMapper json;
    private final TaxRateService taxRates;
    private final GradeService grades;

    public MasterDataChangeService(JdbcTemplate jdbc, ObjectMapper json, TaxRateService taxRates, GradeService grades) {
        this.jdbc = jdbc;
        this.json = json;
        this.taxRates = taxRates;
        this.grades = grades;
    }

    @Transactional(readOnly = true)
    public List<MasterDataChange> pending() {
        List<MasterDataChange> out = new ArrayList<>();
        List<TaxRateView> rates = taxRates.list();
        for (TaxRateView rate : rates) {
            if (!"PENDING".equals(rate.status())) {
                continue;
            }
            // The rate it would replace: the approved one of the same kind that is in force or starts later.
            String before = rates.stream()
                    .filter(r -> ("ACTIVE".equals(r.status()) || "SCHEDULED".equals(r.status()))
                            && Objects.equals(r.taxType(), rate.taxType()) && Objects.equals(r.appliesTo(), rate.appliesTo()))
                    .findFirst().map(r -> number(r.ratePct()) + "%").orElse(null);
            out.add(new MasterDataChange("TAX_RATE", rate.id(), rate.code(),
                    List.of(new MasterDataChange.Difference(null, "ratePct", before, number(rate.ratePct()) + "%")),
                    rate.effectiveFrom(), rate.createdBy(), rate.mine()));
        }
        GradeRulesView rules = grades.rules();
        GradeRulesView.RuleSet waiting = rules.pending();
        if (waiting != null) {
            List<MasterDataChange.Difference> differences = compare(rules.current().rules(), waiting.rules());
            String record = differences.stream().map(MasterDataChange.Difference::subject).distinct().collect(Collectors.joining(", "));
            out.add(new MasterDataChange("GRADE_RULES", waiting.id(), record, differences, null, waiting.submittedBy(),
                    waiting.mine()));
        }
        return out;
    }

    @Transactional(readOnly = true)
    public List<MasterDataHistoryRow> history(int limit) {
        String marks = LISTS.stream().map(l -> "?").collect(Collectors.joining(", "));
        List<Object> args = new ArrayList<>(LISTS);
        args.add(Math.min(Math.max(limit, 1), 500));
        return jdbc.query("""
                SELECT a.id, a.at, u.full_name AS by_name, a.action, a.entity_type, a.entity_id,
                       a.old_value::text AS old_value, a.new_value::text AS new_value,
                       (SELECT COALESCE(b.new_value ->> 'code', b.new_value ->> 'nameEn', b.new_value ->> 'name')
                          FROM admin.audit_log b
                         WHERE b.entity_type = a.entity_type AND b.entity_id = a.entity_id
                           AND COALESCE(b.new_value ->> 'code', b.new_value ->> 'nameEn', b.new_value ->> 'name') IS NOT NULL
                         ORDER BY b.id DESC
                         LIMIT 1) AS known_name
                  FROM admin.audit_log a
                  LEFT JOIN auth.users u ON u.id = a.user_id
                 WHERE a.entity_type IN (%s)
                 ORDER BY a.id DESC
                 LIMIT ?
                """.formatted(marks), (rs, i) -> {
            JsonNode before = tree(rs.getString("old_value"));
            JsonNode after = tree(rs.getString("new_value"));
            Timestamp at = rs.getTimestamp("at");
            return new MasterDataHistoryRow(rs.getLong("id"), at == null ? null : at.toInstant(), rs.getString("by_name"),
                    rs.getString("action"), rs.getString("entity_type"),
                    record(before, after, rs.getString("known_name"), rs.getLong("entity_id")),
                    differences(before, after));
        }, args.toArray());
    }

    private static List<MasterDataChange.Difference> compare(List<GradeRule> now, List<GradeRule> next) {
        Map<String, GradeRule> current = now.stream().collect(Collectors.toMap(GradeRule::grade, Function.identity()));
        List<MasterDataChange.Difference> out = new ArrayList<>();
        for (GradeRule rule : next) {
            GradeRule old = current.get(rule.grade());
            add(out, rule.grade(), "maxKnotsPerM", old == null ? null : old.maxKnotsPerM(), rule.maxKnotsPerM());
            add(out, rule.grade(), "maxKnotSizeMm", old == null ? null : old.maxKnotSizeMm(), rule.maxKnotSizeMm());
            add(out, rule.grade(), "maxSplitMm", old == null ? null : old.maxSplitMm(), rule.maxSplitMm());
            add(out, rule.grade(), "maxWanePct", old == null ? null : old.maxWanePct(), rule.maxWanePct());
            add(out, rule.grade(), "rotInsect", old == null ? null : old.rotInsect(), rule.rotInsect());
            add(out, rule.grade(), "maxMoisturePct", old == null ? null : old.maxMoisturePct(), rule.maxMoisturePct());
            add(out, rule.grade(), "priceFactor", old == null ? null : old.priceFactor(), rule.priceFactor());
        }
        return out;
    }

    private static void add(List<MasterDataChange.Difference> out, String subject, String field, Object from, Object to) {
        String a = text(from);
        String b = text(to);
        if (!Objects.equals(a, b)) {
            out.add(new MasterDataChange.Difference(subject, field, a, b));
        }
    }

    private static String text(Object value) {
        return value == null ? null : value instanceof BigDecimal n ? number(n) : value.toString();
    }

    private static String number(BigDecimal value) {
        return value == null ? null : value.stripTrailingZeros().toPlainString();
    }

    private JsonNode tree(String text) {
        if (text == null) {
            return null;
        }
        try {
            return json.readTree(text);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Cannot read audit value", ex);
        }
    }

    /** knownName: the record's name from another of its audit entries, for one that holds only what changed. */
    private static String record(JsonNode before, JsonNode after, String knownName, long id) {
        for (String field : List.of("code", "nameEn", "name")) {
            for (JsonNode node : new JsonNode[] {after, before}) {
                if (node != null && node.hasNonNull(field)) {
                    return node.get(field).asText();
                }
            }
        }
        return knownName != null ? knownName : "#" + id;
    }

    /** The plain fields that changed; a new record or a list of rules has none to show. */
    private static List<MasterDataChange.Difference> differences(JsonNode before, JsonNode after) {
        List<MasterDataChange.Difference> out = new ArrayList<>();
        if (before == null || after == null || !before.isObject() || !after.isObject()) {
            return out;
        }
        after.fieldNames().forEachRemaining(field -> {
            JsonNode to = after.get(field);
            JsonNode from = before.get(field);
            if (out.size() < MAX_DIFFERENCES && !IGNORED.contains(field) && !Objects.equals(from, to) && !to.isContainerNode()) {
                out.add(new MasterDataChange.Difference(null, field, from == null || from.isNull() ? null : from.asText(),
                        to.isNull() ? null : to.asText()));
            }
        });
        return out;
    }
}
