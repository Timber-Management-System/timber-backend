package lk.timbertrack.admin.fr57_master_data.service;

import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Locale;
import lk.timbertrack.admin.fr57_master_data.api.dto.UnitInput;
import lk.timbertrack.admin.fr57_master_data.api.dto.UnitView;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.error.ApiException;
import lk.timbertrack.core.error.NotFoundException;
import lk.timbertrack.core.error.PlatformErrorCode;
import lk.timbertrack.core.security.CurrentUser;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** FR-57 units of measure (S-12.8). Stock, yield and wastage stay in m³; other units are for entry and display. */
@Service
public class UnitService {

    private static final String TABLE = "admin.units";

    private final JdbcTemplate jdbc;
    private final AuditService audit;

    public UnitService(JdbcTemplate jdbc, AuditService audit) {
        this.jdbc = jdbc;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public List<UnitView> list() {
        return jdbc.query("SELECT * FROM admin.units ORDER BY CASE unit_type WHEN 'VOLUME' THEN 0 WHEN 'LENGTH' THEN 1 ELSE 2 END, id",
                (rs, i) -> unit(rs));
    }

    @Transactional
    public UnitView create(UnitInput in) {
        String code = in.code().trim().toUpperCase(Locale.ROOT);
        Integer same = jdbc.queryForObject("SELECT count(*) FROM admin.units WHERE lower(code) = lower(?)", Integer.class, code);
        if (same != null && same > 0) {
            throw new ApiException(MasterDataErrorCode.DUPLICATE_CODE, "Unit code " + code + " is already used (codes are never reused)");
        }
        Long me = CurrentUser.requireId();
        Long id = jdbc.queryForObject("""
                INSERT INTO admin.units (code, name, symbol, unit_type, factor, default_for, created_by, updated_by)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?) RETURNING id
                """, Long.class, code, in.name().trim(), in.symbol().trim(), in.unitType(), factor(in), blankToNull(in.defaultFor()),
                me, me);
        UnitView created = get(id);
        audit.record("CREATE", TABLE, id, null, created);
        return created;
    }

    @Transactional
    public UnitView update(long id, UnitInput in) {
        UnitView before = get(id);
        if (!before.code().equalsIgnoreCase(in.code().trim()) || !before.unitType().equals(in.unitType())) {
            throw new ApiException(PlatformErrorCode.VALIDATION_FAILED, "A unit's code and type cannot change");
        }
        if (in.version() != null && in.version() != before.version()) {
            throw new ApiException(PlatformErrorCode.VERSION_CONFLICT, "This unit was changed by someone else. Reload it and try again.");
        }
        boolean active = in.active() == null ? before.active() : in.active();
        BigDecimal factor = factor(in);
        if (before.base() && (!active || factor.compareTo(BigDecimal.ONE) != 0)) {
            throw new ApiException(PlatformErrorCode.VALIDATION_FAILED, "The base unit stays active with a conversion of 1");
        }
        if (before.active() && !active) {
            Integer used = jdbc.queryForObject("SELECT count(*) FROM admin.product_sizes WHERE unit_id = ? AND active", Integer.class, id);
            if (used != null && used > 0) {
                throw new ApiException(MasterDataErrorCode.UNIT_IN_USE, used + " active product sizes are sold in this unit");
            }
        }
        jdbc.update("""
                UPDATE admin.units SET name = ?, symbol = ?, factor = ?, default_for = ?, active = ?, version = version + 1,
                       updated_at = now(), updated_by = ? WHERE id = ?
                """, in.name().trim(), in.symbol().trim(), factor, blankToNull(in.defaultFor()), active, CurrentUser.requireId(), id);
        UnitView after = get(id);
        audit.record("UPDATE", TABLE, id, before, after);
        return after;
    }

    private static BigDecimal factor(UnitInput in) {
        if ("COUNT".equals(in.unitType())) {
            return null;
        }
        if (in.factor() == null) {
            throw new ApiException(PlatformErrorCode.VALIDATION_FAILED, "Give the conversion to the base unit (factor)");
        }
        return in.factor();
    }

    private UnitView get(long id) {
        return jdbc.query("SELECT * FROM admin.units WHERE id = ?", (rs, i) -> unit(rs), id).stream().findFirst()
                .orElseThrow(() -> new NotFoundException("Unit", id));
    }

    private static UnitView unit(ResultSet rs) throws SQLException {
        String type = rs.getString("unit_type");
        String code = rs.getString("code");
        BigDecimal factor = rs.getBigDecimal("factor");
        return new UnitView(rs.getLong("id"), code, rs.getString("name"), rs.getString("symbol"), type,
                "VOLUME".equals(type) ? "m³" : "LENGTH".equals(type) ? "m" : null,
                factor == null ? null : factor.stripTrailingZeros(), rs.getString("default_for"), rs.getBoolean("active"),
                "M3".equals(code) || "M".equals(code), rs.getLong("version"));
    }

    private static String blankToNull(String text) {
        return text == null || text.isBlank() ? null : text.trim();
    }
}
