package lk.timbertrack.inventory.fr30_stock_by_location.service;

import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.error.ApiException;
import lk.timbertrack.core.error.PlatformErrorCode;
import lk.timbertrack.core.reference.ReferenceGenerator;
import lk.timbertrack.core.security.CurrentUser;
import lk.timbertrack.inventory.fr30_stock_by_location.api.dto.StockLineInput;
import lk.timbertrack.inventory.fr30_stock_by_location.api.dto.StockLineView;
import lk.timbertrack.inventory.fr31_stock_movements.service.StockPosting;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * FR-30: the stock lines the inventory pages list, and adding stock. A new line arrives as a RECEIVE movement. Editing
 * moves a line to its next stage (log, work in progress, sawn timber); quantities otherwise change only by movement.
 */
@Service
public class StockLineService {

    private static final String LINES = """
            SELECT s.id, s.item_code, s.item_type, sp.common_name AS species, s.grade, s.size, s.length_m, s.location_id,
                   l.name AS location, l.type AS location_type, s.on_hand_m3, s.reserved_m3, s.on_hand_qty, s.reserved_qty,
                   s.min_threshold_m3, s.unit_cost, s.batch_no, lg.log_no AS log_code, s.created_at, s.updated_at
              FROM inventory.stock_items s
              LEFT JOIN admin.species sp ON sp.id = s.species_id
              LEFT JOIN inventory.locations l ON l.id = s.location_id
              LEFT JOIN felling.logs lg ON lg.id = s.log_id
            """;

    private final JdbcTemplate jdbc;
    private final StockPosting posting;
    private final ReferenceGenerator references;
    private final AuditService audit;

    public StockLineService(JdbcTemplate jdbc, StockPosting posting, ReferenceGenerator references, AuditService audit) {
        this.jdbc = jdbc;
        this.posting = posting;
        this.references = references;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public List<StockLineView> lines() {
        Map<Long, List<StockLineView.Reservation>> reserved = reservations();
        return jdbc.query(LINES + " ORDER BY s.item_code", (rs, i) -> line(rs, reserved));
    }

    @Transactional(readOnly = true)
    public StockLineView line(long id) {
        Map<Long, List<StockLineView.Reservation>> reserved = reservations();
        return jdbc.queryForObject(LINES + " WHERE s.id = ?", (rs, i) -> line(rs, reserved), id);
    }

    @Transactional
    public StockLineView create(StockLineInput in) {
        String code = in.code() == null || in.code().isBlank()
                ? references.next(in.itemType().equals("SAWN") ? "FT" : in.itemType()) : in.code().trim().toUpperCase(Locale.ROOT);
        if (jdbc.queryForObject("SELECT count(*) FROM inventory.stock_items WHERE item_code = ?", Integer.class, code) > 0) {
            throw new ApiException(PlatformErrorCode.DATA_CONFLICT, "Stock item " + code + " already exists.");
        }
        Long user = CurrentUser.idOrNull();
        long id = jdbc.queryForObject("""
                INSERT INTO inventory.stock_items (item_code, item_type, species_id, grade, size, length_m, location_id,
                       min_threshold_m3, status, created_by, updated_by)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, 'AVAILABLE', ?, ?) RETURNING id
                """, Long.class, code, in.itemType(), species(in.species()), blankToNull(in.grade()), blankToNull(in.size()),
                in.lengthM(), location(in.location()), in.minThresholdM3(), user, user);
        StockPosting.Line line = posting.lock(id);
        posting.change(id, in.quantityM3());
        posting.record(line, "RECEIVE", 1, in.quantityM3(), "Stock added", null, "POSTED");
        audit.record("CREATE", "inventory.stock_items", id, null, in);
        return line(id);
    }

    @Transactional
    public StockLineView update(long id, StockLineInput in) {
        StockPosting.Line line = posting.lock(id);
        StockLineView before = line(id);
        boolean newStage = !Objects.equals(before.itemType(), in.itemType());
        BigDecimal delta = in.quantityM3().subtract(line.onHand());
        if (delta.signum() != 0 && !newStage) {
            throw new ApiException(PlatformErrorCode.VALIDATION_FAILED,
                    "Change the quantity with a stock movement. Editing changes it only when the stage changes.");
        }
        if (line.reserved().signum() > 0 && newStage) {
            throw new ApiException(PlatformErrorCode.VALIDATION_FAILED, "Release the reservation before changing the stage.");
        }
        jdbc.update("""
                UPDATE inventory.stock_items SET item_type = ?, species_id = ?, grade = ?, size = ?, length_m = ?,
                       min_threshold_m3 = ?, updated_at = now(), updated_by = ?, version = version + 1
                 WHERE id = ?
                """, in.itemType(), species(in.species()), blankToNull(in.grade()), blankToNull(in.size()), in.lengthM(),
                in.minThresholdM3(), CurrentUser.idOrNull(), id);
        long destination = location(in.location());
        if (delta.signum() != 0) {
            posting.change(id, delta);
            posting.record(line, "ADJUST", delta.signum(), delta.abs(),
                    "Stage change " + before.itemType() + " to " + in.itemType(), null, "POSTED");
        }
        if (!Objects.equals(line.locationId(), destination)) {
            jdbc.update("UPDATE inventory.stock_items SET location_id = ? WHERE id = ?", destination, id);
        }
        audit.record("UPDATE", "inventory.stock_items", id, before, in);
        return line(id);
    }

    private long species(String name) {
        List<Long> found = jdbc.queryForList(
                "SELECT id FROM admin.species WHERE lower(common_name) = lower(?) ORDER BY id", Long.class, name.trim());
        if (found.isEmpty()) {
            throw new ApiException(PlatformErrorCode.VALIDATION_FAILED,
                    "Unknown species \"" + name.trim() + "\". Add it under Admin, Master data first.");
        }
        return found.get(0);
    }

    /** The location with this name or code; a new name creates it. */
    @Transactional
    public long location(String name) {
        String wanted = name.trim();
        List<Long> found = jdbc.queryForList(
                "SELECT id FROM inventory.locations WHERE lower(name) = lower(?) OR lower(code) = lower(?) ORDER BY id",
                Long.class, wanted, wanted);
        if (!found.isEmpty()) {
            return found.get(0);
        }
        Long user = CurrentUser.idOrNull();
        return jdbc.queryForObject("""
                INSERT INTO inventory.locations (code, name, type, active, created_by, updated_by)
                VALUES (?, ?, 'STORAGE', true, ?, ?) RETURNING id
                """, Long.class, references.next("LOC"), wanted, user, user);
    }

    private Map<Long, List<StockLineView.Reservation>> reservations() {
        Map<Long, List<StockLineView.Reservation>> byItem = new HashMap<>();
        jdbc.query("""
                SELECT r.id, r.item_id, r.reference_type, COALESCE(r.reference_no, o.order_no, '') AS reference, r.reserved_m3
                  FROM inventory.stock_reservations r
                  LEFT JOIN sales.sales_orders o ON r.reference_type = 'SALES_ORDER' AND o.id = r.reference_id
                 WHERE r.status = 'ACTIVE'
                 ORDER BY r.id
                """, rs -> {
            byItem.computeIfAbsent(rs.getLong("item_id"), k -> new ArrayList<>()).add(new StockLineView.Reservation(
                    rs.getLong("id"), rs.getString("reference_type"), rs.getString("reference"),
                    rs.getBigDecimal("reserved_m3")));
        });
        return byItem;
    }

    private static StockLineView line(ResultSet rs, Map<Long, List<StockLineView.Reservation>> reserved) throws SQLException {
        long id = rs.getLong("id");
        return new StockLineView(id, rs.getString("item_code"), rs.getString("item_type"), rs.getString("species"),
                rs.getString("grade"), rs.getString("size"), rs.getBigDecimal("length_m"),
                rs.getObject("location_id", Long.class), rs.getString("location"), rs.getString("location_type"),
                rs.getBigDecimal("on_hand_m3"), rs.getBigDecimal("reserved_m3"), rs.getInt("on_hand_qty"),
                rs.getInt("reserved_qty"), rs.getBigDecimal("min_threshold_m3"), rs.getBigDecimal("unit_cost"),
                rs.getString("batch_no"), rs.getString("log_code"), instant(rs.getTimestamp("created_at")),
                instant(rs.getTimestamp("updated_at")), reserved.getOrDefault(id, List.of()));
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private static Instant instant(Timestamp value) {
        return value == null ? null : value.toInstant();
    }
}
