package lk.timbertrack.finance.fr49_profitability.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.sql.Date;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lk.timbertrack.finance.fr49_profitability.api.dto.MarginTargets;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.error.ApiException;
import lk.timbertrack.core.error.PlatformErrorCode;
import lk.timbertrack.core.security.CurrentUser;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * FR-49 margin targets (S-28.7). Each start date is one row of finance.margin_settings, so earlier targets are kept;
 * saving again on the same day changes that day's row.
 */
@Service
public class MarginTargetService {

    private static final String TABLE = "finance.margin_settings";

    private static final TypeReference<Map<String, BigDecimal>> TARGETS = new TypeReference<>() {
    };

    private final JdbcTemplate jdbc;
    private final ObjectMapper json;
    private final AuditService audit;

    public MarginTargetService(JdbcTemplate jdbc, ObjectMapper json, AuditService audit) {
        this.jdbc = jdbc;
        this.json = json;
        this.audit = audit;
    }

    /** The targets in force today, with every active species listed. */
    @Transactional(readOnly = true)
    public MarginTargets current() {
        Row row = row(LocalDate.now());
        Map<String, BigDecimal> saved = row == null ? Map.of() : row.targets();
        List<MarginTargets.SpeciesTarget> species = jdbc.query(
                "SELECT id, common_name FROM admin.species WHERE active ORDER BY common_name",
                (rs, i) -> new MarginTargets.SpeciesTarget(rs.getLong("id"), rs.getString("common_name"),
                        saved.get(String.valueOf(rs.getLong("id")))));
        if (row == null) {
            return new MarginTargets(ProfitabilityService.DEFAULT_SETTINGS.targetPct(),
                    ProfitabilityService.DEFAULT_SETTINGS.floorPct(), null, species, null);
        }
        return new MarginTargets(row.target(), row.minimum(), row.warnWithin(), species, row.from());
    }

    @Transactional
    public MarginTargets save(MarginTargets in) {
        if (in.minimumPct().compareTo(in.targetPct()) > 0) {
            throw new ApiException(PlatformErrorCode.VALIDATION_FAILED, "The minimum margin cannot be above the target");
        }
        Map<String, BigDecimal> targets = new LinkedHashMap<>();
        for (MarginTargets.SpeciesTarget target : in.speciesTargets()) {
            if (target.targetPct() == null) {
                continue;
            }
            if (target.targetPct().compareTo(in.minimumPct()) < 0) {
                throw new ApiException(PlatformErrorCode.VALIDATION_FAILED, "A species target cannot be below the minimum margin");
            }
            targets.put(String.valueOf(target.speciesId()), target.targetPct());
        }
        MarginTargets before = current();
        LocalDate today = LocalDate.now();
        Long me = CurrentUser.requireId();
        String text = write(targets);
        Long id = jdbc.queryForList("SELECT id FROM finance.margin_settings WHERE effective_from = ? ORDER BY id DESC LIMIT 1",
                Long.class, Date.valueOf(today)).stream().findFirst().orElse(null);
        if (id == null) {
            id = jdbc.queryForObject("""
                    INSERT INTO finance.margin_settings (target_margin_pct, warning_margin_pct, warn_within_pts, species_targets,
                                                         effective_from, created_by, updated_by)
                    VALUES (?, ?, ?, ?::jsonb, ?, ?, ?) RETURNING id
                    """, Long.class, in.targetPct(), in.minimumPct(), in.warnWithinPts(), text, Date.valueOf(today), me, me);
        } else {
            jdbc.update("""
                    UPDATE finance.margin_settings SET target_margin_pct = ?, warning_margin_pct = ?, warn_within_pts = ?,
                           species_targets = ?::jsonb, version = version + 1, updated_at = now(), updated_by = ? WHERE id = ?
                    """, in.targetPct(), in.minimumPct(), in.warnWithinPts(), text, me, id);
        }
        MarginTargets after = current();
        audit.record("UPDATE", TABLE, id, before, after);
        return after;
    }

    /** Species name to its own target, for the profitability screen. */
    @Transactional(readOnly = true)
    public Map<String, BigDecimal> targetsByName(LocalDate day) {
        Row row = row(day);
        Map<String, BigDecimal> out = new LinkedHashMap<>();
        if (row != null && !row.targets().isEmpty()) {
            jdbc.query("SELECT id, common_name FROM admin.species", rs -> {
                BigDecimal target = row.targets().get(String.valueOf(rs.getLong("id")));
                if (target != null) {
                    out.put(rs.getString("common_name"), target);
                }
            });
        }
        return out;
    }

    private record Row(BigDecimal target, BigDecimal minimum, BigDecimal warnWithin, Map<String, BigDecimal> targets,
            LocalDate from) {
    }

    private Row row(LocalDate day) {
        return jdbc.query("""
                SELECT target_margin_pct, warning_margin_pct, warn_within_pts, species_targets::text AS targets, effective_from
                  FROM finance.margin_settings
                 WHERE effective_from <= ? AND target_margin_pct IS NOT NULL AND warning_margin_pct IS NOT NULL
                 ORDER BY effective_from DESC, id DESC
                 LIMIT 1
                """, (rs, i) -> new Row(rs.getBigDecimal("target_margin_pct"), rs.getBigDecimal("warning_margin_pct"),
                rs.getBigDecimal("warn_within_pts"), read(rs.getString("targets")), rs.getDate("effective_from").toLocalDate()),
                Date.valueOf(day)).stream().findFirst().orElse(null);
    }

    private Map<String, BigDecimal> read(String text) {
        if (text == null) {
            return Map.of();
        }
        try {
            return json.readValue(text, TARGETS);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Cannot read the species margin targets", ex);
        }
    }

    private String write(Map<String, BigDecimal> targets) {
        try {
            return json.writeValueAsString(targets);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Cannot write the species margin targets", ex);
        }
    }
}
