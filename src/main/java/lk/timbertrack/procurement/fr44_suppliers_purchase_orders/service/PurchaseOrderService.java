package lk.timbertrack.procurement.fr44_suppliers_purchase_orders.service;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.crud.CrudService;
import lk.timbertrack.core.error.ApiException;
import lk.timbertrack.core.error.PlatformErrorCode;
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

@Service
public class PurchaseOrderService extends CrudService<PurchaseOrder, PurchaseOrderRequest, PurchaseOrderResponse> {

    private static final Set<String> FILTERS = Set.of("poNo", "supplierId", "orderDate", "expectedDate", "status", "approvedBy");
    private static final Set<String> SORTS = Set.of("id", "createdAt", "updatedAt", "poNo", "supplierId", "orderDate", "expectedDate", "totalLkr", "status", "approvedBy", "approvedAt");
    private static final Set<String> SEARCH = Set.of("poNo");

    private final ReferenceGenerator references;
    private final PurchaseOrderLineRepository purchaseOrderLineRepository;

    public PurchaseOrderService(
            PurchaseOrderRepository repository,
            AuditService audit,
            ReferenceGenerator references,
            PurchaseOrderLineRepository purchaseOrderLineRepository) {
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
    protected void beforeCreate(PurchaseOrder entity, PurchaseOrderRequest request) {
        validateDates(entity.getOrderDate(), entity.getExpectedDate());

        if (entity.getPoNo() == null) {
            entity.setPoNo(references.next("PO"));
        }
    }

    @Override
    protected void beforeUpdate(PurchaseOrder entity, PurchaseOrderRequest request) {
        if (!"DRAFT".equals(entity.getStatus())) {
            throw new ApiException(
                    PlatformErrorCode.INVALID_STATUS,
                    "Only draft purchase orders can be updated.");
        }

        validateDates(entity.getOrderDate(), entity.getExpectedDate());
    }

    private void validateDates(LocalDate orderDate, LocalDate expectedDate) {
        if (orderDate != null && expectedDate != null && expectedDate.isBefore(orderDate)) {
            throw new ApiException(
                    PlatformErrorCode.VALIDATION_FAILED,
                    "Expected delivery date cannot be before the order date.");
        }
    }

    /**
     * Send for approval.
     * Status: DRAFT -> PENDING.
     */
    @Transactional
    public PurchaseOrderResponse submit(Long id, ActionRequest body) {
        if (purchaseOrderLineRepository.findByPoIdOrderByIdAsc(id).isEmpty()) {
            throw new ApiException(
                    PlatformErrorCode.VALIDATION_FAILED,
                    "A purchase order must contain at least one line before submission.");
        }

        return transition(id, body, "submit", Set.of("DRAFT"), "PENDING", false, entity -> { });
    }

    /**
     * Approve the PO. BR-07 maker-checker is enforced by CrudService.transition.
     * Status: PENDING -> APPROVED.
     */
    @Transactional
    public PurchaseOrderResponse approve(Long id, ActionRequest body) {
        return transition(id, body, "approve", Set.of("PENDING"), "APPROVED", true, entity -> { });
    }

    /**
     * Cancel the PO.
     * Status: DRAFT / PENDING / APPROVED -> CANCELLED.
     */
    @Transactional
    public PurchaseOrderResponse cancel(Long id, ActionRequest body) {
        requireReason(body);
        return transition(id, body, "cancel", Set.of("DRAFT", "PENDING", "APPROVED"), "CANCELLED", false, entity -> { });
    }

    /** Lists purchase order lines belonging to a purchase order. */
    @Transactional(readOnly = true)
    public List<PurchaseOrderLineResponse> listLines(Long id) {
        load(id);
        return purchaseOrderLineRepository.findByPoIdOrderByIdAsc(id)
                .stream()
                .map(PurchaseOrderLineMapper::toResponse)
                .toList();
    }

    /** Adds a line to a draft purchase order. */
    @Transactional
    public PurchaseOrderLineResponse addPurchaseOrderLine(Long id, PurchaseOrderLineRequest request) {
        PurchaseOrder parent = load(id);

        if (!"DRAFT".equals(parent.getStatus())) {
            throw new ApiException(
                    PlatformErrorCode.INVALID_STATUS,
                    "Purchase order lines can only be added while the purchase order is in DRAFT status.");
        }

        PurchaseOrderLine child = new PurchaseOrderLine();
        PurchaseOrderLineMapper.apply(request, child);
        child.setPoId(id);
        child = purchaseOrderLineRepository.saveAndFlush(child);

        PurchaseOrderLineResponse response = PurchaseOrderLineMapper.toResponse(child);
        audit.record("CREATE", "procurement.purchase_order_lines", child.getId(), null, response);
        return response;
    }
}