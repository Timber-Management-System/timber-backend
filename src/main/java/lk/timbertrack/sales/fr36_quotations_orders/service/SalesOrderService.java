package lk.timbertrack.sales.fr36_quotations_orders.service;

import java.util.List;
import java.util.Set;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.crud.CrudService;
import lk.timbertrack.core.reference.ReferenceGenerator;
import lk.timbertrack.core.web.ActionRequest;
import lk.timbertrack.sales.fr36_quotations_orders.api.dto.SalesOrderLineRequest;
import lk.timbertrack.sales.fr36_quotations_orders.api.dto.SalesOrderLineResponse;
import lk.timbertrack.sales.fr36_quotations_orders.api.dto.SalesOrderRequest;
import lk.timbertrack.sales.fr36_quotations_orders.api.dto.SalesOrderResponse;
import lk.timbertrack.sales.fr36_quotations_orders.domain.SalesOrder;
import lk.timbertrack.sales.fr36_quotations_orders.domain.SalesOrderLine;
import lk.timbertrack.sales.fr36_quotations_orders.repository.SalesOrderLineRepository;
import lk.timbertrack.sales.fr36_quotations_orders.repository.SalesOrderRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * FR-36 Quotations and orders: business logic for sales.sales_orders.
 * List / get / create / update are handled by {@link CrudService} (paging, filters, version check, audit log).
 * Put the business rules in the hooks and action methods below. See README.md in this folder.
 */
@Service
public class SalesOrderService extends CrudService<SalesOrder, SalesOrderRequest, SalesOrderResponse> {

    private static final Set<String> FILTERS = Set.of("orderNo", "customerId", "quotationId", "orderDate", "expectedDate", "status", "cancelReason");
    private static final Set<String> SORTS = Set.of("id", "createdAt", "updatedAt", "orderNo", "customerId", "quotationId", "orderDate", "expectedDate", "amountLkr", "status", "cancelReason");
    private static final Set<String> SEARCH = Set.of("orderNo");

    private final ReferenceGenerator references;
    private final SalesOrderLineRepository salesOrderLineRepository;

    public SalesOrderService(SalesOrderRepository repository, AuditService audit, ReferenceGenerator references, SalesOrderLineRepository salesOrderLineRepository) {
        super(repository, audit);
        this.references = references;
        this.salesOrderLineRepository = salesOrderLineRepository;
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
        // TODO(FR-36): add business checks for a new row here (see README.md in this folder).
        if (e.getOrderNo() == null) {
            e.setOrderNo(references.next("SO"));
        }
    }

    @Override
    protected void beforeUpdate(SalesOrder e, SalesOrderRequest r) {
        // TODO(FR-36): block changes that the current status does not allow (for example after approval).
    }

    /**
     * Confirm: BR-08 credit limit / hold, BR-05 reserve stock for each line.
     * Status: DRAFT -> CONFIRMED.
     */
    @Transactional
    public SalesOrderResponse confirm(Long id, ActionRequest body) {
        // TODO(FR-36): call BR-05, BR-08 here before the status changes, then add any extra checks this step needs.
        return transition(id, body, "confirm", Set.of("DRAFT"), "CONFIRMED", false, e -> { });
    }

    /**
     * Cancel with a reason (store it in cancel_reason) and release reservations.
     * Status: DRAFT / CONFIRMED -> CANCELLED.
     */
    @Transactional
    public SalesOrderResponse cancel(Long id, ActionRequest body) {
        requireReason(body);
        // TODO(FR-36): add any extra checks this step needs.
        return transition(id, body, "cancel", Set.of("DRAFT", "CONFIRMED"), "CANCELLED", false, e -> e.setCancelReason(body.reason()));
    }

    /** sales.sales_order_lines rows under one sales_orders row. */
    @Transactional(readOnly = true)
    public List<SalesOrderLineResponse> listLines(Long id) {
        load(id);
        return salesOrderLineRepository.findByOrderIdOrderByIdAsc(id).stream().map(SalesOrderLineMapper::toResponse).toList();
    }

    /** Adds one sales.sales_order_lines row under a sales_orders row. */
    @Transactional
    public SalesOrderLineResponse addSalesOrderLine(Long id, SalesOrderLineRequest request) {
        load(id);
        // TODO(FR-36): check the parent's status allows new lines and apply any business rule.
        SalesOrderLine child = new SalesOrderLine();
        SalesOrderLineMapper.apply(request, child);
        child.setOrderId(id);
        child = salesOrderLineRepository.saveAndFlush(child);
        SalesOrderLineResponse out = SalesOrderLineMapper.toResponse(child);
        audit.record("CREATE", "sales.sales_order_lines", child.getId(), null, out);
        return out;
    }
}
