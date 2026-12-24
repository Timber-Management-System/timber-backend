package lk.timbertrack.sales.fr38_dispatch.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Date;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.error.ApiException;
import lk.timbertrack.core.error.NotFoundException;
import lk.timbertrack.core.error.PlatformErrorCode;
import lk.timbertrack.core.reference.ReferenceGenerator;
import lk.timbertrack.core.security.CurrentUser;
import lk.timbertrack.sales.fr38_dispatch.api.dto.DispatchDesk;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * FR-38 page: plan a delivery for a confirmed sales order, send it and record that it arrived. Sending takes the timber
 * out of the order's reservations (BR-05), and never sends a batch that failed inspection or to a customer on hold.
 */
@Service
public class DispatchDeskService {

    private static final Set<String> STATUSES = Set.of("PLANNED", "DISPATCHED", "DELIVERED");

    private final JdbcTemplate jdbc;
    private final ReferenceGenerator references;
    private final AuditService audit;

    public DispatchDeskService(JdbcTemplate jdbc, ReferenceGenerator references, AuditService audit) {
        this.jdbc = jdbc;
        this.references = references;
        this.audit = audit;
    }

    private record Head(long id, String no, String status, LocalDate date, String vehicle, String driver,
            String receivedBy) {
    }

    private record OrderRow(long id, String status, long customerId) {
    }

    private record Planned(long id, long orderLineId, BigDecimal quantity) {
    }

    @Transactional(readOnly = true)
    public DispatchDesk.View view() {
        List<Long> ids = jdbc.queryForList("""
                SELECT o.id FROM sales.sales_orders o
                 WHERE o.status IN ('CONFIRMED', 'IN_PRODUCTION', 'READY', 'DISPATCHED', 'DELIVERED')
                   AND EXISTS (SELECT 1 FROM sales.sales_order_lines l WHERE l.order_id = o.id)
                 ORDER BY (o.status IN ('DISPATCHED', 'DELIVERED')), o.expected_date NULLS LAST, o.id DESC LIMIT 100
                """, Long.class);
        List<String> vehicles = jdbc.queryForList(
                "SELECT reg_no FROM transport.vehicles WHERE status IN ('ACTIVE', 'STANDBY') ORDER BY reg_no", String.class);
        return new DispatchDesk.View(ids.stream().map(this::entry).toList(), vehicles);
    }

    @Transactional
    public DispatchDesk.Order save(DispatchDesk.Save in) {
        if (in.status() == null || !STATUSES.contains(in.status())) {
            throw invalid("Unknown status.");
        }
        OrderRow order = lockOrder(in.orderId());
        Head head = head(in.orderId());
        boolean open = head != null && (head.status().equals("SCHEDULED") || head.status().equals("IN_TRANSIT"));
        if (head != null && head.status().equals("IN_TRANSIT")) {
            if (!in.status().equals("DELIVERED")) {
                throw new ApiException(PlatformErrorCode.INVALID_STATUS,
                        "This delivery has left. It can only be marked as delivered.");
            }
            deliver(order, head.id(), in.receivedBy());
            return entry(in.orderId());
        }
        if (!Set.of("CONFIRMED", "IN_PRODUCTION", "READY").contains(order.status())) {
            throw new ApiException(PlatformErrorCode.INVALID_STATUS, "Nothing is left to send for this order.");
        }
        if (in.status().equals("DELIVERED")) {
            throw invalid("Mark the delivery as dispatched first.");
        }
        long dispatchId = write(order, open ? head : null, in);
        if (in.status().equals("DISPATCHED")) {
            send(order, dispatchId);
        }
        return entry(in.orderId());
    }

    /** Sends a delivery that was entered through the generic dispatch endpoints. */
    @Transactional
    public void dispatchStored(long dispatchId) {
        List<Long> orderIds = jdbc.queryForList(
                "SELECT order_id FROM sales.dispatches WHERE id = ?", Long.class, dispatchId);
        if (orderIds.isEmpty()) {
            throw new NotFoundException("sales.dispatches", dispatchId);
        }
        OrderRow order = lockOrder(orderIds.get(0));
        String status = jdbc.queryForObject("SELECT status FROM sales.dispatches WHERE id = ? FOR UPDATE", String.class,
                dispatchId);
        if (!status.equals("SCHEDULED")) {
            throw new ApiException(PlatformErrorCode.INVALID_STATUS, "Only a scheduled delivery can be sent.");
        }
        send(order, dispatchId);
    }

    /** Creates or changes the scheduled delivery and its planned quantities. */
    private long write(OrderRow order, Head head, DispatchDesk.Save in) {
        if (in.deliveryDate() == null) {
            throw invalid("Give the delivery date.");
        }
        Long vehicle = null;
        if (!blank(in.vehicle())) {
            List<Long> found = jdbc.queryForList("SELECT id FROM transport.vehicles WHERE lower(reg_no) = lower(?)",
                    Long.class, in.vehicle().trim());
            if (found.isEmpty()) {
                throw invalid("Unknown vehicle " + in.vehicle().trim() + ". Add it under Vehicles and drivers first.");
            }
            vehicle = found.get(0);
        }
        List<DispatchDesk.Line> lines = in.lines() == null ? List.of() : in.lines().stream()
                .filter(l -> l.quantityM3() != null && l.quantityM3().signum() != 0).toList();
        if (lines.isEmpty()) {
            throw invalid("Give a quantity to send.");
        }
        for (DispatchDesk.Line line : lines) {
            List<BigDecimal> remaining = jdbc.queryForList("""
                    SELECT quantity_m3 - dispatched_m3 FROM sales.sales_order_lines WHERE id = ? AND order_id = ?
                    """, BigDecimal.class, line.lineId(), order.id());
            if (remaining.isEmpty()) {
                throw invalid("A line does not belong to this order.");
            }
            if (line.quantityM3().signum() < 0 || line.quantityM3().compareTo(remaining.get(0)) > 0) {
                throw invalid("Only " + remaining.get(0).toPlainString() + " m3 is left to send on a line.");
            }
        }
        Long user = CurrentUser.idOrNull();
        String driver = blank(in.driver()) ? null : in.driver().trim();
        long id;
        if (head == null) {
            id = jdbc.queryForObject("""
                    INSERT INTO sales.dispatches (dispatch_no, order_id, dispatch_date, vehicle_id, driver_name, status,
                           created_by, updated_by) VALUES (?, ?, ?, ?, ?, 'SCHEDULED', ?, ?) RETURNING id
                    """, Long.class, references.next("DSP"), order.id(), Date.valueOf(in.deliveryDate()), vehicle, driver,
                    user, user);
            audit.record("CREATE", "sales.dispatches", id, null, in);
        } else {
            id = head.id();
            jdbc.update("""
                    UPDATE sales.dispatches SET dispatch_date = ?, vehicle_id = ?, driver_name = ?, version = version + 1,
                           updated_at = now(), updated_by = ? WHERE id = ?
                    """, Date.valueOf(in.deliveryDate()), vehicle, driver, user, id);
            audit.record("UPDATE", "sales.dispatches", id, null, in);
        }
        // Rows are reused, never deleted.
        List<Long> rows = jdbc.queryForList("SELECT id FROM sales.dispatch_lines WHERE dispatch_id = ? ORDER BY id",
                Long.class, id);
        for (int i = 0; i < Math.max(rows.size(), lines.size()); i++) {
            Long lineId = i < lines.size() ? lines.get(i).lineId() : null;
            BigDecimal quantity = i < lines.size() ? lines.get(i).quantityM3() : BigDecimal.ZERO;
            if (i < rows.size()) {
                jdbc.update("""
                        UPDATE sales.dispatch_lines SET order_line_id = ?, quantity_m3 = ?, version = version + 1,
                               updated_at = now(), updated_by = ? WHERE id = ?
                        """, lineId, quantity, user, rows.get(i));
            } else {
                jdbc.update("""
                        INSERT INTO sales.dispatch_lines (dispatch_id, order_line_id, quantity_m3, created_by, updated_by)
                        VALUES (?, ?, ?, ?, ?)
                        """, id, lineId, quantity, user, user);
            }
        }
        return id;
    }

    private void send(OrderRow order, long dispatchId) {
        requireNotOnHold(order);
        List<Planned> planned = jdbc.query("""
                SELECT id, order_line_id, quantity_m3 FROM sales.dispatch_lines
                 WHERE dispatch_id = ? AND quantity_m3 > 0 AND movement_id IS NULL AND order_line_id IS NOT NULL
                 ORDER BY id
                """, (rs, i) -> new Planned(rs.getLong("id"), rs.getLong("order_line_id"),
                        rs.getBigDecimal("quantity_m3")), dispatchId);
        if (planned.isEmpty()) {
            throw invalid("The delivery has no quantities to send.");
        }
        String number = jdbc.queryForObject("SELECT dispatch_no FROM sales.dispatches WHERE id = ?", String.class,
                dispatchId);
        for (Planned line : planned) {
            take(order, dispatchId, number, line);
        }
        Long user = CurrentUser.idOrNull();
        jdbc.update("""
                UPDATE sales.dispatches SET status = 'IN_TRANSIT', version = version + 1, updated_at = now(), updated_by = ?
                 WHERE id = ?
                """, user, dispatchId);
        jdbc.update("""
                UPDATE sales.sales_orders o SET status = 'DISPATCHED', version = o.version + 1, updated_at = now(),
                       updated_by = ?
                 WHERE o.id = ? AND NOT EXISTS (SELECT 1 FROM sales.sales_order_lines l
                                                 WHERE l.order_id = o.id AND l.dispatched_m3 < l.quantity_m3)
                """, user, order.id());
        audit.record("DISPATCH", "sales.dispatches", dispatchId, "SCHEDULED", "IN_TRANSIT");
    }

    private record Source(long reservationId, long itemId, String code, BigDecimal reserved, BigDecimal onHand,
            int pieces, Long locationId, boolean rejected) {
    }

    /** Takes one planned quantity from the stock the order reserved for that product. */
    private void take(OrderRow order, long dispatchId, String number, Planned line) {
        List<Source> sources = jdbc.query("""
                SELECT r.id AS reservation_id, s.id AS item_id, s.item_code, r.reserved_m3, s.on_hand_m3, s.on_hand_qty,
                       s.location_id,
                       EXISTS (SELECT 1 FROM sawmill.quality_inspections q
                                WHERE q.batch_no = s.batch_no AND q.status = 'REJECTED') AS rejected
                  FROM sales.sales_order_lines l
                  JOIN inventory.stock_reservations r
                    ON r.reference_type = 'SALES_ORDER' AND r.reference_id = l.order_id AND r.status = 'ACTIVE'
                  JOIN inventory.stock_items s ON s.id = r.item_id
                   AND (l.species_id IS NULL OR s.species_id = l.species_id)
                   AND (COALESCE(l.grade, '') = '' OR s.grade = l.grade)
                   AND (COALESCE(l.size, '') = '' OR s.size = l.size)
                 WHERE l.id = ? ORDER BY r.id
                   FOR UPDATE OF r, s
                """, (rs, i) -> new Source(rs.getLong("reservation_id"), rs.getLong("item_id"), rs.getString("item_code"),
                        rs.getBigDecimal("reserved_m3"), rs.getBigDecimal("on_hand_m3"), rs.getInt("on_hand_qty"),
                        rs.getObject("location_id", Long.class), rs.getBoolean("rejected")), line.orderLineId());
        Long user = CurrentUser.idOrNull();
        BigDecimal left = line.quantity();
        boolean reuseRow = true;
        for (Source source : sources) {
            if (left.signum() <= 0) {
                break;
            }
            BigDecimal quantity = left.min(source.reserved()).min(source.onHand());
            if (quantity.signum() <= 0) {
                continue;
            }
            if (source.rejected()) {
                throw new ApiException(PlatformErrorCode.DATA_CONFLICT,
                        "Stock " + source.code() + " is from a batch that failed quality inspection.");
            }
            int pieces = BigDecimal.valueOf(source.pieces()).multiply(quantity)
                    .divide(source.onHand(), 0, RoundingMode.DOWN).intValue();
            jdbc.update("""
                    UPDATE inventory.stock_items SET on_hand_m3 = on_hand_m3 - ?, on_hand_qty = on_hand_qty - ?,
                           reserved_m3 = GREATEST(reserved_m3 - ?, 0), version = version + 1, updated_at = now(),
                           updated_by = ? WHERE id = ?
                    """, quantity, pieces, quantity, user, source.itemId());
            jdbc.update("""
                    UPDATE inventory.stock_reservations
                       SET status = CASE WHEN reserved_m3 <= ? THEN 'CONSUMED' ELSE status END,
                           reserved_m3 = CASE WHEN reserved_m3 <= ? THEN reserved_m3 ELSE reserved_m3 - ? END,
                           version = version + 1, updated_at = now(), updated_by = ?
                     WHERE id = ?
                    """, quantity, quantity, quantity, user, source.reservationId());
            long movement = jdbc.queryForObject("""
                    INSERT INTO inventory.stock_movements (movement_no, item_id, type, from_location_id, quantity_m3,
                           direction, reason, reference_type, reference_id, reference_no, status, posted_at, posted_by,
                           created_by, updated_by)
                    VALUES (?, ?, 'ISSUE', ?, ?, -1, 'Dispatched to customer', 'DISPATCH', ?, ?, 'POSTED', now(), ?, ?, ?)
                    RETURNING id
                    """, Long.class, references.next("MV"), source.itemId(), source.locationId(), quantity, dispatchId,
                    number, user, user, user);
            if (reuseRow) {
                jdbc.update("""
                        UPDATE sales.dispatch_lines SET stock_item_id = ?, quantity_m3 = ?, movement_id = ?,
                               version = version + 1, updated_at = now(), updated_by = ? WHERE id = ?
                        """, source.itemId(), quantity, movement, user, line.id());
                reuseRow = false;
            } else {
                jdbc.update("""
                        INSERT INTO sales.dispatch_lines (dispatch_id, order_line_id, stock_item_id, quantity_m3,
                               movement_id, created_by, updated_by) VALUES (?, ?, ?, ?, ?, ?, ?)
                        """, dispatchId, line.orderLineId(), source.itemId(), quantity, movement, user, user);
            }
            left = left.subtract(quantity);
        }
        if (left.signum() > 0) {
            throw new ApiException(PlatformErrorCode.DATA_CONFLICT, "Not enough stock is reserved for this order: "
                    + left.toPlainString() + " m3 short. Check the reservation.");
        }
        jdbc.update("""
                UPDATE sales.sales_order_lines SET dispatched_m3 = dispatched_m3 + ?, version = version + 1,
                       updated_at = now(), updated_by = ? WHERE id = ?
                """, line.quantity(), user, line.orderLineId());
    }

    private void requireNotOnHold(OrderRow order) {
        Boolean blocked = jdbc.queryForObject("""
                SELECT c.on_hold AND NOT EXISTS (SELECT 1 FROM sales.credit_overrides v
                        WHERE v.customer_id = c.id AND (v.order_id = ? OR v.order_id IS NULL) AND v.status = 'APPROVED')
                  FROM sales.customers c WHERE c.id = ?
                """, Boolean.class, order.id(), order.customerId());
        if (Boolean.TRUE.equals(blocked)) {
            throw new ApiException(PlatformErrorCode.DATA_CONFLICT, "The customer is on credit hold.");
        }
    }

    private void deliver(OrderRow order, long dispatchId, String receivedBy) {
        if (blank(receivedBy)) {
            throw invalid("Enter who received the delivery.");
        }
        Long user = CurrentUser.idOrNull();
        jdbc.update("""
                UPDATE sales.dispatches SET status = 'DELIVERED', received_by = ?, delivered_at = now(),
                       version = version + 1, updated_at = now(), updated_by = ? WHERE id = ?
                """, receivedBy.trim(), user, dispatchId);
        jdbc.update("""
                UPDATE sales.sales_orders o SET status = 'DELIVERED', version = o.version + 1, updated_at = now(),
                       updated_by = ?
                 WHERE o.id = ? AND o.status = 'DISPATCHED' AND NOT EXISTS (SELECT 1 FROM sales.dispatches d
                        WHERE d.order_id = o.id AND d.status IN ('SCHEDULED', 'IN_TRANSIT'))
                """, user, order.id());
        audit.record("DELIVER", "sales.dispatches", dispatchId, "IN_TRANSIT", "DELIVERED");
    }

    private DispatchDesk.Order entry(long orderId) {
        Head head = head(orderId);
        boolean moreToSend = jdbc.queryForObject("""
                SELECT count(*) FROM sales.sales_order_lines WHERE order_id = ? AND dispatched_m3 < quantity_m3
                """, Integer.class, orderId) > 0;
        // A delivered note with more to send makes way for the next delivery.
        Head shown = head != null && head.status().equals("DELIVERED") && moreToSend ? null : head;
        boolean sent = shown != null && !shown.status().equals("SCHEDULED");
        List<DispatchDesk.Item> items = new ArrayList<>(jdbc.query("""
                SELECT l.id, sp.common_name, l.grade, l.size, l.quantity_m3, l.unit_price,
                       COALESCE(q.discount_pct, 0) AS discount, l.quantity_m3 - l.dispatched_m3 AS remaining,
                       (SELECT COALESCE(sum(r.reserved_m3), 0) FROM inventory.stock_reservations r
                          JOIN inventory.stock_items s ON s.id = r.item_id
                         WHERE r.reference_type = 'SALES_ORDER' AND r.reference_id = l.order_id AND r.status = 'ACTIVE'
                           AND (l.species_id IS NULL OR s.species_id = l.species_id)
                           AND (COALESCE(l.grade, '') = '' OR s.grade = l.grade)
                           AND (COALESCE(l.size, '') = '' OR s.size = l.size)) AS reserved,
                       (SELECT sum(d.quantity_m3) FROM sales.dispatch_lines d
                         WHERE d.dispatch_id = ? AND d.order_line_id = l.id) AS planned
                  FROM sales.sales_order_lines l
                  JOIN sales.sales_orders o ON o.id = l.order_id
                  LEFT JOIN sales.quotations q ON q.id = o.quotation_id
                  LEFT JOIN admin.species sp ON sp.id = l.species_id
                 WHERE l.order_id = ? ORDER BY l.id
                """, (rs, i) -> {
            BigDecimal planned = rs.getBigDecimal("planned");
            BigDecimal reserved = rs.getBigDecimal("reserved");
            BigDecimal quantity = shown != null ? (planned == null ? BigDecimal.ZERO : planned)
                    : rs.getBigDecimal("remaining").min(reserved).max(BigDecimal.ZERO);
            return new DispatchDesk.Item(rs.getLong("id"), rs.getString("common_name"), rs.getString("grade"),
                    rs.getString("size"), rs.getBigDecimal("quantity_m3"), sent ? quantity : reserved, quantity,
                    rs.getBigDecimal("unit_price"), rs.getBigDecimal("discount"));
        }, shown == null ? -1L : shown.id(), orderId));
        String status = !sent ? "PLANNED" : shown.status().equals("DELIVERED") ? "DELIVERED" : "DISPATCHED";
        return jdbc.queryForObject("""
                SELECT o.order_no, o.expected_date, c.name, c.address, c.phone FROM sales.sales_orders o
                  JOIN sales.customers c ON c.id = o.customer_id WHERE o.id = ?
                """, (rs, i) -> {
            LocalDate expected = rs.getDate("expected_date") == null ? null : rs.getDate("expected_date").toLocalDate();
            return new DispatchDesk.Order(orderId, rs.getString("order_no"), rs.getString("name"),
                    rs.getString("address"), rs.getString("phone"), shown == null ? expected : shown.date(), status,
                    shown == null ? null : shown.no(), shown == null ? null : shown.vehicle(),
                    shown == null ? null : shown.driver(), shown == null ? null : shown.receivedBy(), items);
        }, orderId);
    }

    private OrderRow lockOrder(long id) {
        List<OrderRow> found = jdbc.query(
                "SELECT id, status, customer_id FROM sales.sales_orders WHERE id = ? FOR UPDATE",
                (rs, i) -> new OrderRow(rs.getLong("id"), rs.getString("status"), rs.getLong("customer_id")), id);
        if (found.isEmpty()) {
            throw new NotFoundException("sales.sales_orders", id);
        }
        return found.get(0);
    }

    /** The latest delivery of an order that was not cancelled. */
    private Head head(long orderId) {
        List<Head> found = jdbc.query("""
                SELECT d.id, d.dispatch_no, d.status, d.dispatch_date, v.reg_no, d.driver_name, d.received_by
                  FROM sales.dispatches d LEFT JOIN transport.vehicles v ON v.id = d.vehicle_id
                 WHERE d.order_id = ? AND d.status <> 'CANCELLED' ORDER BY d.id DESC LIMIT 1
                """, (rs, i) -> new Head(rs.getLong("id"), rs.getString("dispatch_no"), rs.getString("status"),
                        rs.getDate("dispatch_date") == null ? null : rs.getDate("dispatch_date").toLocalDate(),
                        rs.getString("reg_no"), rs.getString("driver_name"), rs.getString("received_by")), orderId);
        return found.isEmpty() ? null : found.get(0);
    }

    private static boolean blank(String value) {
        return value == null || value.isBlank();
    }

    private static ApiException invalid(String message) {
        return new ApiException(PlatformErrorCode.VALIDATION_FAILED, message);
    }
}
