package lk.timbertrack.admin.fr57_master_data.service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import lk.timbertrack.admin.fr57_master_data.api.dto.VolumeSettingsInput;
import lk.timbertrack.admin.fr57_master_data.api.dto.VolumeSettingsView;
import lk.timbertrack.businessrules.BusinessRuleCode;
import lk.timbertrack.businessrules.BusinessRuleViolation;
import lk.timbertrack.businessrules.br13_volume_method.VolumeCalculator;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.security.CurrentUser;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * FR-57.3 volume and calculation settings: one approved row in admin.volume_settings that every module reads
 * through {@link #current()}. After the first log is recorded, the method, bark basis and diameter unit are locked
 * (BR-13, BR-15) so that all volumes stay comparable; units for display and the by-product rule can still change.
 */
@Service
public class VolumeSettingService {

    /** What other modules need to calculate and compare volumes. */
    public record CurrentVolumeSettings(VolumeCalculator.Formula method, String barkBasis, String diameterUnit, int roundingScale,
            String byProductsCountAs) {
    }

    private static final String CURRENT = """
            SELECT v.id, v.formula, v.bark_basis, v.volume_unit, v.diameter_unit, v.by_products_count_as,
                   COALESCE(v.rounding_scale, 3) AS rounding_scale, v.updated_at, a.full_name AS approved_by_name,
                   u.full_name AS updated_by_name
              FROM admin.volume_settings v
              LEFT JOIN auth.users a ON a.id = v.approved_by
              LEFT JOIN auth.users u ON u.id = v.updated_by
             WHERE v.status = 'APPROVED'
             ORDER BY v.effective_from DESC NULLS LAST, v.id DESC
             LIMIT 1
            """;

    private final NamedParameterJdbcTemplate jdbc;
    private final AuditService audit;

    public VolumeSettingService(NamedParameterJdbcTemplate jdbc, AuditService audit) {
        this.jdbc = jdbc;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public VolumeSettingsView get() {
        LocalDate lockedSince = lockedSince();
        return jdbc.getJdbcTemplate().queryForObject(CURRENT, (rs, i) -> new VolumeSettingsView(
                rs.getString("formula"), rs.getString("bark_basis"), rs.getString("volume_unit"), rs.getString("diameter_unit"),
                rs.getString("by_products_count_as"), rs.getInt("rounding_scale"), lockedSince, rs.getString("approved_by_name"),
                rs.getTimestamp("updated_at").toInstant(),
                rs.getString("updated_by_name") == null ? "System" : rs.getString("updated_by_name")));
    }

    /** For other modules (FR-11, FR-16, FR-17, FR-24, FR-26): the method and bark basis in force. */
    @Transactional(readOnly = true)
    public CurrentVolumeSettings current() {
        VolumeSettingsView v = get();
        return new CurrentVolumeSettings(VolumeCalculator.Formula.valueOf(v.method()), v.barkBasis(), v.diameterUnit(),
                v.roundingScale(), v.byProductsCountAs());
    }

    /**
     * Saves the settings. Once a log exists, changing the method, bark basis or diameter unit is refused with
     * VOLUME_SETTINGS_LOCKED (409). The change is audited with old and new values.
     */
    @Transactional
    public VolumeSettingsView save(VolumeSettingsInput in) {
        VolumeSettingsView before = get();
        LocalDate lockedSince = before.lockedSince();
        if (lockedSince != null) {
            List<String> changed = new ArrayList<>();
            if (!before.method().equals(in.method())) {
                changed.add("method");
            }
            if (!before.barkBasis().equals(in.barkBasis())) {
                changed.add("bark basis");
            }
            if (!before.diameterUnit().equals(in.diameterUnit())) {
                changed.add("diameter unit");
            }
            if (!changed.isEmpty()) {
                throw new BusinessRuleViolation(BusinessRuleCode.VOLUME_SETTINGS_LOCKED, "The " + String.join(", ", changed)
                        + " cannot change: volumes have been recorded since " + lockedSince + " (BR-13)");
            }
        }
        Long id = jdbc.getJdbcTemplate().queryForObject("SELECT id FROM admin.volume_settings WHERE status = 'APPROVED' "
                + "ORDER BY effective_from DESC NULLS LAST, id DESC LIMIT 1", Long.class);
        jdbc.update("""
                UPDATE admin.volume_settings
                   SET formula = :method, bark_basis = :bark, volume_unit = :unit, diameter_unit = :diameter,
                       by_products_count_as = :byProducts, updated_at = now(), updated_by = :me, version = version + 1
                 WHERE id = :id
                """, new MapSqlParameterSource("method", in.method()).addValue("bark", in.barkBasis()).addValue("unit", in.volumeUnit())
                .addValue("diameter", in.diameterUnit()).addValue("byProducts", in.byProductsCountAs())
                .addValue("me", CurrentUser.idOrNull()).addValue("id", id));
        VolumeSettingsView after = get();
        audit.record("UPDATE", "admin.volume_settings", id, before, after);
        return after;
    }

    /** The Colombo day the first log was recorded, or null while there is none. */
    private LocalDate lockedSince() {
        return jdbc.getJdbcTemplate().queryForObject(
                "SELECT (min(created_at) AT TIME ZONE 'Asia/Colombo')::date FROM felling.logs", LocalDate.class);
    }
}
