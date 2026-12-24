package lk.timbertrack.inventory.fr29_stock_overview.service;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import lk.timbertrack.businessrules.br05_no_negative_stock.StockAvailabilityRule;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.error.ApiException;
import lk.timbertrack.core.error.NotFoundException;
import lk.timbertrack.core.error.PlatformErrorCode;
import lk.timbertrack.core.security.CurrentUser;
import lk.timbertrack.inventory.fr29_stock_overview.api.dto.ReleaseInput;
import lk.timbertrack.inventory.fr29_stock_overview.api.dto.ReserveInput;
import lk.timbertrack.inventory.fr31_stock_movements.service.StockPosting;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** FR-29: hold timber by hand and let it go again. Holds made by a sales order are changed on the order (FR-36). */
@Service
public class StockHoldService {

    private final JdbcTemplate jdbc;
    private final StockPosting posting;
    private final AuditService audit;

    public StockHoldService(JdbcTemplate jdbc, StockPosting posting, AuditService audit) {
        this.jdbc = jdbc;
        this.posting = posting;
        this.audit = audit;
    }

    @Transactional
    public void reserve(ReserveInput in) {
        StockPosting.Line line = posting.lock(in.itemId());
        StockAvailabilityRule.check(line.onHand(), line.reserved(), in.quantityM3());
        Long user = CurrentUser.idOrNull();
        long id = jdbc.queryForObject("""
                INSERT INTO inventory.stock_reservations (item_id, reference_type, reference_no, reserved_m3, status,
                       created_by, updated_by)
                VALUES (?, 'MANUAL', ?, ?, 'ACTIVE', ?, ?) RETURNING id
                """, Long.class, line.id(), in.reference() == null ? "" : in.reference().trim(), in.quantityM3(), user, user);
        change(line.id(), in.quantityM3(), user);
        audit.record("RESERVE", "inventory.stock_reservations", id, null, in);
    }

    @Transactional
    public void release(long reservationId, ReleaseInput in) {
        List<Map<String, Object>> found = jdbc.queryForList("""
                SELECT item_id, reference_type, reserved_m3 FROM inventory.stock_reservations
                 WHERE id = ? AND status = 'ACTIVE' FOR UPDATE
                """, reservationId);
        if (found.isEmpty()) {
            throw new NotFoundException("inventory.stock_reservations", reservationId);
        }
        Map<String, Object> hold = found.get(0);
        if ("SALES_ORDER".equals(hold.get("reference_type"))) {
            throw new ApiException(PlatformErrorCode.VALIDATION_FAILED,
                    "This timber is held by a sales order. Change or cancel the order instead.");
        }
        BigDecimal held = (BigDecimal) hold.get("reserved_m3");
        BigDecimal quantity = in.quantityM3();
        if (quantity.compareTo(held) > 0) {
            throw new ApiException(PlatformErrorCode.VALIDATION_FAILED, "Only " + held.toPlainString() + " m3 is reserved.");
        }
        Long user = CurrentUser.idOrNull();
        boolean all = quantity.compareTo(held) == 0;
        jdbc.update("""
                UPDATE inventory.stock_reservations
                   SET reserved_m3 = CASE WHEN ? THEN reserved_m3 ELSE reserved_m3 - ? END,
                       status = CASE WHEN ? THEN 'RELEASED' ELSE status END, updated_at = now(), updated_by = ?,
                       version = version + 1
                 WHERE id = ?
                """, all, quantity, all, user, reservationId);
        change(((Number) hold.get("item_id")).longValue(), quantity.negate(), user);
        audit.record("RELEASE", "inventory.stock_reservations", reservationId, null, in);
    }

    private void change(long itemId, BigDecimal delta, Long user) {
        jdbc.update("""
                UPDATE inventory.stock_items SET reserved_m3 = greatest(reserved_m3 + ?, 0), updated_at = now(),
                       updated_by = ?, version = version + 1
                 WHERE id = ?
                """, delta, user, itemId);
    }
}
