package lk.timbertrack.procurement.fr44_suppliers_purchase_orders.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Set;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.error.ApiException;
import lk.timbertrack.core.error.PlatformErrorCode;
import lk.timbertrack.core.crud.CrudService;
import lk.timbertrack.core.reference.ReferenceGenerator;
import lk.timbertrack.core.web.ActionRequest;
import lk.timbertrack.procurement.fr44_suppliers_purchase_orders.api.dto.PurchaseOrderLineRequest;
import lk.timbertrack.procurement.fr44_suppliers_purchase_orders.api.dto.PurchaseOrderLineResponse;
import lk.timbertrack.procurement.fr44_suppliers_purchase_orders.api.dto.PurchaseOrderRequest;
import lk.timbertrack.procurement.fr44_suppliers_purchase_orders.api.dto.PurchaseOrderResponse;
import lk.timbertrack.procurement.fr44_suppliers_purchase_orders.domain.PurchaseOrder;
import lk.timbertrack.procurement.fr44_suppliers_purchase_orders.domain.PurchaseOrderLine;
import lk.timbertrack.procurement.fr44_suppliers_purchase_orders.repository.PurchaseOrderLineRepository;
import lk.timbertrack.procurement.fr44_suppliers_purchase_orders.repository.PurchaseOrderRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * FR-44 Suppliers and purchase orders: business logic for procurement.purchase_orders.
 * List / get / create / update are handled by {@link CrudService} (paging, filters, version check, audit log).
 * Put the business rules in the hooks and action methods below. See README.md in this folder.
 */
@Service
public class PurchaseOrderService extends CrudService<PurchaseOrder, PurchaseOrderRequest, PurchaseOrderResponse> {

    private static final Set<String> FILTERS = Set.of("poNo", "supplierId", "orderDate", "expectedDate", "status", "approvedBy");
    private static final Set<String> SORTS = Set.of("id", "createdAt", "updatedAt", "poNo", "supplierId", "orderDate", "expectedDate", "totalLkr", "status", "approvedBy", "approvedAt");
    private static final Set<String> SEARCH = Set.of("poNo");

    private final ReferenceGenerator references;
    private final PurchaseOrderLineRepository purchaseOrderLineRepository;

    public PurchaseOrderService(PurchaseOrderRepository repository, AuditService audit, ReferenceGenerator references, PurchaseOrderLineRepository purchaseOrderLineRepository) {
        super(repository, audit);
        this.references = references;
        this.purchaseOrderLineRepository = purchaseOrderLineRepository;
    }

    @Override
    protected String auditName() {
        return "procurement.purchase_orders";
    }

    @Override
    protected PurchaseOrder newEntity() {
        return new PurchaseOrder();
    }

    @Override
    protected void apply(PurchaseOrderRequest request, PurchaseOrder entity) {
        PurchaseOrderMapper.apply(request, entity);
    }

    @Override
    protected PurchaseOrderResponse toResponse(PurchaseOrder entity) {
        return PurchaseOrderMapper.toResponse(entity);
    }

    @Override
    protected Long versionOf(PurchaseOrderRequest request) {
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
    protected void beforeCreate(PurchaseOrder e, PurchaseOrderRequest r) {
        checkDates(e);
        if (e.getPoNo() == null) {
            e.setPoNo(references.next("PO"));
        }
    }

    @Override
    protected void beforeUpdate(PurchaseOrder e, PurchaseOrderRequest r) {
        if (!"DRAFT".equals(e.getStatus())) {
            throw new ApiException(PlatformErrorCode.INVALID_STATUS, "Only draft purchase orders can be updated.");
        }
        checkDates(e);
    }

    private static void checkDates(PurchaseOrder e) {
        if (e.getOrderDate() != null && e.getExpectedDate() != null && e.getExpectedDate().isBefore(e.getOrderDate())) {
            throw new ApiException(PlatformErrorCode.VALIDATION_FAILED,
                    "The expected delivery date cannot be before the order date.");
        }
    }

    /**
     * Send for approval.
     * Status: DRAFT -> PENDING.
     */
    @Transactional
    public PurchaseOrderResponse submit(Long id, ActionRequest body) {
        if (purchaseOrderLineRepository.findByPoIdOrderByIdAsc(id).isEmpty()) {
            throw new ApiException(PlatformErrorCode.VALIDATION_FAILED, "Add at least one line before submitting the order.");
        }
        return transition(id, body, "submit", Set.of("DRAFT"), "PENDING", false, e -> { });
    }

    /**
     * Approve the PO. BR-07 maker-checker.
     * Status: PENDING -> APPROVED. Records approved_by / approved_at and checks BR-07 (maker cannot approve).
     */
    @Transactional
    public PurchaseOrderResponse approve(Long id, ActionRequest body) {
        // TODO(FR-44): call BR-07 here before the status changes, then add any extra checks this step needs.
        return transition(id, body, "approve", Set.of("PENDING"), "APPROVED", true, e -> { });
    }

    /**
     * Cancel the PO.
     * Status: DRAFT / PENDING / APPROVED -> CANCELLED.
     */
    @Transactional
    public PurchaseOrderResponse cancel(Long id, ActionRequest body) {
        requireReason(body);
        // TODO(FR-44): add any extra checks this step needs.
        return transition(id, body, "cancel", Set.of("DRAFT", "PENDING", "APPROVED"), "CANCELLED", false, e -> { });
    }

    /** procurement.purchase_order_lines rows under one purchase_orders row. */
    @Transactional(readOnly = true)
    public List<PurchaseOrderLineResponse> listLines(Long id) {
        load(id);
        return purchaseOrderLineRepository.findByPoIdOrderByIdAsc(id).stream().map(PurchaseOrderLineMapper::toResponse).toList();
    }

    /** Adds one procurement.purchase_order_lines row under a purchase_orders row. */
    @Transactional
    public PurchaseOrderLineResponse addPurchaseOrderLine(Long id, PurchaseOrderLineRequest request) {
        PurchaseOrder order = load(id);
        if (!Set.of("DRAFT", "PENDING").contains(order.getStatus())) {
            throw new ApiException(PlatformErrorCode.DATA_CONFLICT, "Lines cannot be added to a " + order.getStatus() + " purchase order.");
        }
        PurchaseOrderLine child = new PurchaseOrderLine();
        PurchaseOrderLineMapper.apply(request, child);
        child.setPoId(id);
        child = purchaseOrderLineRepository.saveAndFlush(child);
        PurchaseOrderLineResponse out = PurchaseOrderLineMapper.toResponse(child);
        audit.record("CREATE", "procurement.purchase_order_lines", child.getId(), null, out);
        // The order total is the sum of its priced lines.
        order.setTotalLkr(purchaseOrderLineRepository.findByPoIdOrderByIdAsc(id).stream()
                .filter(line -> line.getQuantity() != null && line.getUnitPrice() != null)
                .map(line -> line.getQuantity().multiply(line.getUnitPrice()))
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP));
        return out;
    }
}
