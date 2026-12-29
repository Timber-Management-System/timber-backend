package lk.timbertrack.admin.fr57_master_data.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Locale;
import lk.timbertrack.admin.fr57_master_data.api.dto.ProductSizeInput;
import lk.timbertrack.admin.fr57_master_data.api.dto.ProductSizeView;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.error.ApiException;
import lk.timbertrack.core.error.NotFoundException;
import lk.timbertrack.core.error.PlatformErrorCode;
import lk.timbertrack.core.security.CurrentUser;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** FR-57 products and standard sizes (S-22.5). */
@Service
public class ProductSizeService {

    private static final String TABLE = "admin.product_sizes";

    private static final String SIZES = """
            SELECT p.*, s.common_name AS species, u.code AS unit_code, u.symbol AS unit_symbol
              FROM admin.product_sizes p
              JOIN admin.units u ON u.id = p.unit_id
              LEFT JOIN admin.species s ON s.id = p.species_id
            """;

    private final JdbcTemplate jdbc;
    private final AuditService audit;

    public ProductSizeService(JdbcTemplate jdbc, AuditService audit) {
        this.jdbc = jdbc;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public List<ProductSizeView> list() {
        return jdbc.query(SIZES + " ORDER BY (p.category = 'BY_PRODUCT'), p.product DESC, p.thickness_mm, p.width_mm, p.length_mm, p.code",
                (rs, i) -> size(rs));
    }

    @Transactional
    public ProductSizeView create(ProductSizeInput in) {
        String code = in.code().trim().toUpperCase(Locale.ROOT);
        Integer same = jdbc.queryForObject("SELECT count(*) FROM admin.product_sizes WHERE lower(code) = lower(?)", Integer.class, code);
        if (same != null && same > 0) {
            throw new ApiException(MasterDataErrorCode.DUPLICATE_CODE, "Size code " + code + " is already used (codes are never reused)");
        }
        Long unit = check(in);
        Long me = CurrentUser.requireId();
        Long id = jdbc.queryForObject("""
                INSERT INTO admin.product_sizes (code, product, category, species_id, thickness_mm, width_mm, length_mm, unit_id,
                                                 created_by, updated_by)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?) RETURNING id
                """, Long.class, code, in.product().trim(), in.category(), in.speciesId(), in.thicknessMm(), in.widthMm(),
                in.lengthMm(), unit, me, me);
        ProductSizeView created = get(id);
        audit.record("CREATE", TABLE, id, null, created);
        return created;
    }

    @Transactional
    public ProductSizeView update(long id, ProductSizeInput in) {
        ProductSizeView before = get(id);
        if (!before.code().equalsIgnoreCase(in.code().trim())) {
            throw new ApiException(PlatformErrorCode.VALIDATION_FAILED, "A size's code cannot change");
        }
        if (in.version() != null && in.version() != before.version()) {
            throw new ApiException(PlatformErrorCode.VERSION_CONFLICT, "This size was changed by someone else. Reload it and try again.");
        }
        Long unit = check(in);
        jdbc.update("""
                UPDATE admin.product_sizes SET product = ?, category = ?, species_id = ?, thickness_mm = ?, width_mm = ?,
                       length_mm = ?, unit_id = ?, active = ?, version = version + 1, updated_at = now(), updated_by = ?
                 WHERE id = ?
                """, in.product().trim(), in.category(), in.speciesId(), in.thicknessMm(), in.widthMm(), in.lengthMm(), unit,
                in.active() == null ? before.active() : in.active(), CurrentUser.requireId(), id);
        ProductSizeView after = get(id);
        audit.record("UPDATE", TABLE, id, before, after);
        return after;
    }

    /** Sawn sizes need their dimensions; the unit is active and the species exists. Returns the unit's id. */
    private Long check(ProductSizeInput in) {
        if ("SAWN".equals(in.category()) && (in.thicknessMm() == null || in.widthMm() == null || in.lengthMm() == null)) {
            throw new ApiException(PlatformErrorCode.VALIDATION_FAILED, "A sawn product needs thickness, width and length");
        }
        if (in.speciesId() != null) {
            Integer found = jdbc.queryForObject("SELECT count(*) FROM admin.species WHERE id = ?", Integer.class, in.speciesId());
            if (found == null || found == 0) {
                throw new ApiException(PlatformErrorCode.VALIDATION_FAILED, "Unknown species");
            }
        }
        return jdbc.queryForList("SELECT id FROM admin.units WHERE lower(code) = lower(?) AND active", Long.class, in.unitCode().trim())
                .stream().findFirst()
                .orElseThrow(() -> new ApiException(PlatformErrorCode.VALIDATION_FAILED, "Choose an active unit"));
    }

    private ProductSizeView get(long id) {
        return jdbc.query(SIZES + " WHERE p.id = ?", (rs, i) -> size(rs), id).stream().findFirst()
                .orElseThrow(() -> new NotFoundException("Product size", id));
    }

    private static ProductSizeView size(ResultSet rs) throws SQLException {
        Integer t = integer(rs, "thickness_mm");
        Integer w = integer(rs, "width_mm");
        Integer l = integer(rs, "length_mm");
        BigDecimal volume = t == null || w == null || l == null ? null
                : BigDecimal.valueOf((long) t * w * l).divide(BigDecimal.valueOf(1_000_000_000L), 4, RoundingMode.HALF_UP);
        long species = rs.getLong("species_id");
        Long speciesId = rs.wasNull() ? null : species;
        return new ProductSizeView(rs.getLong("id"), rs.getString("code"), rs.getString("product"), rs.getString("category"),
                speciesId, rs.getString("species"), t, w, l, volume, rs.getString("unit_code"), rs.getString("unit_symbol"),
                rs.getBoolean("active"), rs.getLong("version"));
    }

    private static Integer integer(ResultSet rs, String column) throws SQLException {
        int value = rs.getInt(column);
        return rs.wasNull() ? null : value;
    }
}
