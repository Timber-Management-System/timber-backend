package lk.timbertrack.sawmill.fr25_processing_orders.service;

import java.math.BigDecimal;
import java.util.List;
import lk.timbertrack.businessrules.br05_no_negative_stock.StockAvailabilityRule;
import lk.timbertrack.core.error.ApiException;
import lk.timbertrack.core.error.PlatformErrorCode;
import lk.timbertrack.core.reference.ReferenceGenerator;
import lk.timbertrack.core.security.CurrentUser;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * The stock side of a processing order, in the order's own transaction: release reserves each input log, start issues
 * it (an ISSUE movement), cancelling a released order frees it, and completing marks the logs PROCESSED.
 */
@Component
@Transactional(propagation = Propagation.MANDATORY)
public class ProcessingStock {

    private final JdbcTemplate jdbc;
    private final ReferenceGenerator references;

    public ProcessingStock(JdbcTemplate jdbc, ReferenceGenerator references) {
        this.jdbc = jdbc;
        this.references = references;
    }

    private record Item(long id, long logId, BigDecimal onHand, BigDecimal reserved, Long locationId) {
    }

    public void reserve(Long logId, BigDecimal volume) {
        Item item = lock(logId);
        StockAvailabilityRule.check(item.onHand(), item.reserved(), volume);
        jdbc.update("""
                UPDATE inventory.stock_items SET reserved_m3 = reserved_m3 + ?, status = 'RESERVED', version = version + 1,
                       updated_at = now(), updated_by = ? WHERE id = ?
                """, volume, CurrentUser.idOrNull(), item.id());
    }

    public void release(Long logId, BigDecimal volume) {
        Item item = lock(logId);
        jdbc.update("""
                UPDATE inventory.stock_items SET reserved_m3 = GREATEST(reserved_m3 - ?, 0), status = 'AVAILABLE',
                       version = version + 1, updated_at = now(), updated_by = ? WHERE id = ?
                """, volume, CurrentUser.idOrNull(), item.id());
    }

    public void issue(Long orderId, Long logId, BigDecimal volume) {
        Item item = lock(logId);
        if (item.onHand().compareTo(volume) < 0 || item.reserved().compareTo(volume) < 0) {
            throw new ApiException(PlatformErrorCode.DATA_CONFLICT, "The reserved stock of a log has changed. Cancel and release again.");
        }
        Long user = CurrentUser.idOrNull();
        jdbc.update("""
                UPDATE inventory.stock_items SET on_hand_m3 = on_hand_m3 - ?, reserved_m3 = reserved_m3 - ?,
                       on_hand_qty = CASE WHEN on_hand_m3 - ? <= 0 THEN 0 ELSE on_hand_qty END,
                       status = 'PROCESSING', version = version + 1, updated_at = now(), updated_by = ? WHERE id = ?
                """, volume, volume, volume, user, item.id());
        jdbc.update("""
                INSERT INTO inventory.stock_movements (movement_no, item_id, type, from_location_id, quantity_m3, direction,
                       reason, reference_type, reference_id, status, posted_at, posted_by, created_by, updated_by)
                VALUES (?, ?, 'ISSUE', ?, ?, -1, 'Issued to processing', 'PROCESSING_ORDER', ?, 'POSTED', now(), ?, ?, ?)
                """, references.next("MV"), item.id(), item.locationId(), volume, orderId, user, user, user);
    }

    /** Completion needs the actual output posted in FR-26. */
    public void requirePostedOutput(Long orderId) {
        Integer posted = jdbc.queryForObject(
                "SELECT count(*) FROM sawmill.production_outputs WHERE order_id = ? AND status = 'POSTED'", Integer.class, orderId);
        if (posted == null || posted == 0) {
            throw new ApiException(PlatformErrorCode.DATA_CONFLICT, "Post the production output of this order before completing it.");
        }
    }

    public void markProcessed(List<Long> logIds) {
        for (Long logId : logIds) {
            jdbc.update("""
                    UPDATE felling.logs SET status = 'PROCESSED', version = version + 1, updated_at = now(), updated_by = ?
                     WHERE id = ?
                    """, CurrentUser.idOrNull(), logId);
        }
    }

    private Item lock(Long logId) {
        List<Item> items = jdbc.query("""
                SELECT id, log_id, on_hand_m3, reserved_m3, location_id FROM inventory.stock_items WHERE log_id = ? FOR UPDATE
                """, (rs, i) -> new Item(rs.getLong("id"), rs.getLong("log_id"), rs.getBigDecimal("on_hand_m3"),
                        rs.getBigDecimal("reserved_m3"), rs.getObject("location_id", Long.class)), logId);
        if (items.size() != 1) {
            throw new ApiException(PlatformErrorCode.DATA_CONFLICT, "The received log must have exactly one stock item.");
        }
        return items.get(0);
    }
}
