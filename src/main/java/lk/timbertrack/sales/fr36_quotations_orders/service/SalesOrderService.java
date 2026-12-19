package lk.timbertrack.sales.fr36_quotations_orders.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import lk.timbertrack.businessrules.br05_no_negative_stock.StockAvailabilityRule;
import lk.timbertrack.businessrules.br08_credit_limit.CreditLimitRule;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.crud.CrudService;
import lk.timbertrack.core.error.ApiException;
import lk.timbertrack.core.error.PlatformErrorCode;
import lk.timbertrack.core.reference.ReferenceGenerator;
import lk.timbertrack.core.security.CurrentUser;
import lk.timbertrack.core.time.CompanyClock;
import lk.timbertrack.core.web.ActionRequest;
import lk.timbertrack.sales.fr36_quotations_orders.api.dto.SalesOrderLineRequest;
import lk.timbertrack.sales.fr36_quotations_orders.api.dto.SalesOrderLineResponse;
import lk.timbertrack.sales.fr36_quotations_orders.api.dto.SalesOrderRequest;
import lk.timbertrack.sales.fr36_quotations_orders.api.dto.SalesOrderResponse;
import lk.timbertrack.sales.fr36_quotations_orders.domain.SalesOrder;
import lk.timbertrack.sales.fr36_quotations_orders.domain.SalesOrderLine;
import lk.timbertrack.sales.fr36_quotations_orders.repository.SalesOrderLineRepository;
import lk.timbertrack.sales.fr36_quotations_orders.repository.SalesOrderRepository;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * FR-36 Quotations and orders: business logic for sales.sales_orders.
 */
@Service
@SuppressWarnings({"rawtypes", "unchecked"})
public class SalesOrderService extends CrudService<SalesOrder, SalesOrderRequest, SalesOrderResponse> {

    private static final Set<String> FILTERS = Set.of("orderNo", "customerId", "quotationId", "orderDate", "expectedDate", "status", "cancelReason");
    private static final Set<String> SORTS = Set.of("id", "createdAt", "updatedAt", "orderNo", "customerId", "quotationId", "orderDate", "expectedDate", "amountLkr", "status", "cancelReason");
    private static final Set<String> SEARCH = Set.of("orderNo");

    private final ReferenceGenerator references;
    private final SalesOrderLineRepository salesOrderLineRepository;
    private final JdbcTemplate jdbc;

    public SalesOrderService(
            SalesOrderRepository repository,
            AuditService audit,
            ReferenceGenerator references,
            SalesOrderLineRepository salesOrderLineRepository,
            JdbcTemplate jdbc) {
        super(repository, audit);
        this.references = references;
        this.salesOrderLineRepository = salesOrderLineRepository;
        this.jdbc = jdbc;
    }

    @Override
    protected String auditName() {
        return "sales.sales_orders";
    }

    @Override
    protected SalesOrder newEntity() {
        return new SalesOrder();
    }

    @Override
    protected void apply(SalesOrderRequest request, SalesOrder entity) {
        SalesOrderMapper.apply(request, entity);
    }

    @Override
    protected SalesOrderResponse toResponse(SalesOrder entity) {
        return SalesOrderMapper.toResponse(entity);
    }

    @Override
    protected Long versionOf(SalesOrderRequest request) {
        return request.version();
    }

    @Override
    protected Set<String> filterFields() {
        return FILTERS;
    }

    @Override
    protected Set<String> sortFields() {
        return SORTS;
    }

    @Override
    protected Set<String> searchFields() {
        return SEARCH;
    }

    @Override
    protected void beforeCreate(SalesOrder e, SalesOrderRequest r) {
        ensureCustomerExists(e.getCustomerId());
        if (e.getOrderNo() == null) {
            e.setOrderNo(references.next("SO"));
        }
        if (e.getOrderDate() == null) {
            e.setOrderDate(CompanyClock.today());
        }
        if (e.getAmountLkr() == null) {
            e.setAmountLkr(BigDecimal.ZERO);
        }
    }

    @Override
    protected void beforeUpdate(SalesOrder e, SalesOrderRequest r) {
        if (!"DRAFT".equals(e.getStatus())) {
            throw new ApiException(
                    PlatformErrorCode.INVALID_STATUS,
                    "Cannot edit sales order when status is " + e.getStatus());
        }
        if (r.customerId() != null) {
            ensureCustomerExists(r.customerId());
        }
    }

    /**
     * Confirm: BR-08 credit limit / hold, BR-05 reserve stock for each line.
     * Status: DRAFT -> CONFIRMED.
     */
    @Transactional
    public SalesOrderResponse confirm(Long id, ActionRequest body) {
        return transition(id, body, "confirm", Set.of("DRAFT"), "CONFIRMED", false, order -> {
            enforceCreditLimitBr08(order);
            reserveStockBr05(order);
        });
    }

    /**
     * Cancel with a reason (store it in cancel_reason) and release reservations.
     * Status: DRAFT / CONFIRMED -> CANCELLED.
     */
    @Transactional
    public SalesOrderResponse cancel(Long id, ActionRequest body) {
        requireReason(body);
        return transition(id, body, "cancel", Set.of("DRAFT", "CONFIRMED"), "CANCELLED", false, order -> {
            releaseReservations(order.getId());
            order.setCancelReason(body.reason().trim());
        });
    }

    /** sales.sales_order_lines rows under one sales_orders row. */
    @Transactional(readOnly = true)
    public List<SalesOrderLineResponse> listLines(Long id) {
        load(id);
        return salesOrderLineRepository.findByOrderIdOrderByIdAsc(id).stream()
                .map(SalesOrderLineMapper::toResponse)
                .toList();
    }

    /** Adds one sales.sales_order_lines row under a sales_orders row. */
    @Transactional
    public SalesOrderLineResponse addSalesOrderLine(Long id, SalesOrderLineRequest request) {
        SalesOrder parent = load(id);
        if (!"DRAFT".equals(parent.getStatus())) {
            throw new ApiException(
                    PlatformErrorCode.INVALID_STATUS,
                    "Cannot add lines when sales order status is " + parent.getStatus());
        }

        SalesOrderLine child = new SalesOrderLine();
        SalesOrderLineMapper.apply(request, child);
        child.setOrderId(id);
        child = salesOrderLineRepository.saveAndFlush(child);

        recalculateOrderAmount(parent);

        SalesOrderLineResponse out = SalesOrderLineMapper.toResponse(child);
        audit.record("CREATE", "sales.sales_order_lines", child.getId(), null, out);
        return out;
    }

    private void enforceCreditLimitBr08(SalesOrder order) {
        Map customer = jdbc.queryForMap(
                "SELECT on_hold, credit_limit FROM sales.customers WHERE id = ?",
                order.getCustomerId());

        boolean onHold = Boolean.TRUE.equals(customer.get("on_hold"));
        BigDecimal creditLimit = (BigDecimal) customer.get("credit_limit");

        BigDecimal outstanding = jdbc.queryForObject(
                """
                SELECT COALESCE(SUM(COALESCE(total, 0) - COALESCE(paid_total, 0)), 0)
                FROM sales.invoices
                WHERE customer_id = ? AND status = 'ISSUED'
                """,
                BigDecimal.class,
                order.getCustomerId());

        Integer overrideCount = jdbc.queryForObject(
                """
                SELECT count(*)
                FROM sales.credit_overrides
                WHERE customer_id = ?
                  AND (order_id = ? OR order_id IS NULL)
                  AND status = 'APPROVED'
                """,
                Integer.class,
                order.getCustomerId(),
                order.getId());

        boolean overrideApproved = overrideCount != null && overrideCount > 0;
        CreditLimitRule.check(onHold, creditLimit, outstanding, order.getAmountLkr(), overrideApproved);
    }

    private void reserveStockBr05(SalesOrder order) {
        List<SalesOrderLine> lines = salesOrderLineRepository.findByOrderIdOrderByIdAsc(order.getId());
        if (lines.isEmpty()) {
            return;
        }

        Long actorId = resolveCurrentUserId();

        for (SalesOrderLine line : lines) {
            BigDecimal requested = line.getQuantityM3();
            if (requested == null || requested.signum() <= 0) {
                continue;
            }

            List stockRows = findMatchingStockItems(line);
            BigDecimal totalOnHand = BigDecimal.ZERO;
            BigDecimal totalReserved = BigDecimal.ZERO;

            for (Object rowObj : stockRows) {
                Map row = (Map) rowObj;
                totalOnHand = totalOnHand.add((BigDecimal) row.get("on_hand_m3"));
                totalReserved = totalReserved.add((BigDecimal) row.get("reserved_m3"));
            }

            StockAvailabilityRule.check(totalOnHand, totalReserved, requested);

            BigDecimal remainingToReserve = requested;
            Long primaryReservationId = null;

            for (Object rowObj : stockRows) {
                Map row = (Map) rowObj;
                if (remainingToReserve.signum() <= 0) {
                    break;
                }
                Long itemId = ((Number) row.get("id")).longValue();
                BigDecimal onHand = (BigDecimal) row.get("on_hand_m3");
                BigDecimal reserved = (BigDecimal) row.get("reserved_m3");
                BigDecimal free = StockAvailabilityRule.available(onHand, reserved);
                if (free.signum() <= 0) {
                    continue;
                }

                BigDecimal take = remainingToReserve.min(free);
                Long resId = insertReservation(itemId, order.getId(), take, actorId);
                if (primaryReservationId == null) {
                    primaryReservationId = resId;
                }

                jdbc.update(
                        "UPDATE inventory.stock_items SET reserved_m3 = reserved_m3 + ?, updated_at = now() WHERE id = ?",
                        take,
                        itemId);
                remainingToReserve = remainingToReserve.subtract(take);
            }

            if (primaryReservationId != null) {
                line.setReservationId(primaryReservationId);
                salesOrderLineRepository.saveAndFlush(line);
            }
        }
    }

    private Long resolveCurrentUserId() {
        try {
            return CurrentUser.requireId();
        } catch (RuntimeException ex) {
            return null;
        }
    }

    private List findMatchingStockItems(SalesOrderLine line) {
        StringBuilder sql = new StringBuilder(
                "SELECT id, on_hand_m3, reserved_m3 FROM inventory.stock_items WHERE 1 = 1");
        List args = new ArrayList();

        if (line.getSpeciesId() != null) {
            sql.append(" AND species_id = ?");
            args.add(line.getSpeciesId());
        }
        if (line.getGrade() != null && !line.getGrade().isBlank()) {
            sql.append(" AND grade = ?");
            args.add(line.getGrade());
        }
        if (line.getSize() != null && !line.getSize().isBlank()) {
            sql.append(" AND size = ?");
            args.add(line.getSize());
        }
        sql.append(" ORDER BY id ASC");

        return jdbc.queryForList(sql.toString(), args.toArray());
    }

    private Long insertReservation(Long itemId, Long orderId, BigDecimal qtyM3, Long actorId) {
        KeyHolder kh = new GeneratedKeyHolder();
        jdbc.update(con -> {
            PreparedStatement ps = con.prepareStatement(
                    """
                    INSERT INTO inventory.stock_reservations
                        (item_id, reference_type, reference_id, reserved_m3, status, created_by, updated_by)
                    VALUES (?, 'SALES_ORDER', ?, ?, 'ACTIVE', ?, ?)
                    """,
                    Statement.RETURN_GENERATED_KEYS);
            ps.setLong(1, itemId);
            ps.setLong(2, orderId);
            ps.setBigDecimal(3, qtyM3);
            if (actorId != null) {
                ps.setLong(4, actorId);
                ps.setLong(5, actorId);
            } else {
                ps.setObject(4, null);
                ps.setObject(5, null);
            }
            return ps;
        }, kh);

        Map keys = kh.getKeys();
        if (keys != null && keys.get("id") instanceof Number n) {
            return n.longValue();
        }
        Number key = kh.getKey();
        return key != null ? key.longValue() : null;
    }

    private void releaseReservations(Long orderId) {
        List activeReservations = jdbc.queryForList(
                """
                SELECT id, item_id, reserved_m3
                FROM inventory.stock_reservations
                WHERE reference_type = 'SALES_ORDER' AND reference_id = ? AND status = 'ACTIVE'
                """,
                orderId);

        for (Object resObj : activeReservations) {
            Map res = (Map) resObj;
            Long resId = ((Number) res.get("id")).longValue();
            Long itemId = ((Number) res.get("item_id")).longValue();
            BigDecimal qty = (BigDecimal) res.get("reserved_m3");

            jdbc.update(
                    "UPDATE inventory.stock_reservations SET status = 'RELEASED', updated_at = now() WHERE id = ?",
                    resId);
            jdbc.update(
                    """
                    UPDATE inventory.stock_items
                    SET reserved_m3 = GREATEST(0, reserved_m3 - ?), updated_at = now()
                    WHERE id = ?
                    """,
                    qty,
                    itemId);
        }
    }

    private void recalculateOrderAmount(SalesOrder parent) {
        List<SalesOrderLine> lines = salesOrderLineRepository.findByOrderIdOrderByIdAsc(parent.getId());
        BigDecimal total = lines.stream()
                .map(l -> {
                    if (l.getQuantityM3() == null || l.getUnitPrice() == null) {
                        return BigDecimal.ZERO;
                    }
                    return l.getQuantityM3().multiply(l.getUnitPrice());
                })
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);

        parent.setAmountLkr(total);
        repository.saveAndFlush(parent);
    }

    private void ensureCustomerExists(Long customerId) {
        if (customerId == null) {
            throw new ApiException(PlatformErrorCode.VALIDATION_FAILED, "customerId is required");
        }
        Integer count = jdbc.queryForObject(
                "SELECT count(*) FROM sales.customers WHERE id = ?",
                Integer.class,
                customerId);
        if (count == null || count == 0) {
            throw new ApiException(PlatformErrorCode.VALIDATION_FAILED, "Customer not found: " + customerId);
        }
    }
}
