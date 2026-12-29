package lk.timbertrack.inventory.fr31_stock_movements.service;

import java.math.BigDecimal;
import java.util.List;
import lk.timbertrack.core.error.NotFoundException;
import lk.timbertrack.core.reference.ReferenceGenerator;
import lk.timbertrack.core.security.CurrentUser;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** The one place that changes stock quantities: lock the line, change on_hand, write the ledger row (BR-05, BR-09). */
@Component
@Transactional(propagation = Propagation.MANDATORY)
public class StockPosting {

    public record Line(long id, String code, BigDecimal onHand, BigDecimal reserved, Long locationId) {
    }

    private final JdbcTemplate jdbc;
    private final ReferenceGenerator references;

    public StockPosting(JdbcTemplate jdbc, ReferenceGenerator references) {
        this.jdbc = jdbc;
        this.references = references;
    }

    public Line lock(long itemId) {
        List<Line> found = jdbc.query("""
                SELECT id, item_code, on_hand_m3, reserved_m3, location_id FROM inventory.stock_items WHERE id = ? FOR UPDATE
                """, (rs, i) -> new Line(rs.getLong("id"), rs.getString("item_code"), rs.getBigDecimal("on_hand_m3"),
                        rs.getBigDecimal("reserved_m3"), rs.getObject("location_id", Long.class)), itemId);
        if (found.isEmpty()) {
            throw new NotFoundException("inventory.stock_items", itemId);
        }
        return found.get(0);
    }

    public void change(long itemId, BigDecimal delta) {
        jdbc.update("""
                UPDATE inventory.stock_items
                   SET on_hand_m3 = on_hand_m3 + ?, status = CASE WHEN status = 'PENDING' THEN 'AVAILABLE' ELSE status END,
                       version = version + 1, updated_at = now(), updated_by = ?
                 WHERE id = ?
                """, delta, CurrentUser.idOrNull(), itemId);
    }

    /** Writes one ledger row and returns its id. {@code status} is POSTED, or BLOCKED for a refused attempt. */
    public long record(Line line, String type, int direction, BigDecimal quantity, String reason, String reference,
            String status) {
        Long user = CurrentUser.idOrNull();
        return jdbc.queryForObject("""
                INSERT INTO inventory.stock_movements (movement_no, item_id, type, from_location_id, to_location_id, quantity_m3,
                       direction, reason, reference_type, reference_no, status, posted_at, posted_by, created_by, updated_by)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, 'MANUAL', ?, ?, CASE WHEN ? = 'POSTED' THEN now() END, ?, ?, ?)
                RETURNING id
                """, Long.class, references.next("MV"), line.id(), type, direction < 0 ? line.locationId() : null,
                direction > 0 ? line.locationId() : null, quantity, (short) direction, reason, reference, status, status,
                user, user, user);
    }
}
