package lk.timbertrack.procurement.fr45_goods_received.service;

import java.util.Set;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.crud.CrudService;
import lk.timbertrack.core.error.ApiException;
import lk.timbertrack.core.error.PlatformErrorCode;
import lk.timbertrack.core.reference.ReferenceGenerator;
import lk.timbertrack.procurement.fr44_suppliers_purchase_orders.repository.SupplierRepository;
import lk.timbertrack.procurement.fr44_suppliers_purchase_orders.repository.PurchaseOrderRepository;
import lk.timbertrack.procurement.fr45_goods_received.api.dto.SupplierPaymentRequest;
import lk.timbertrack.procurement.fr45_goods_received.api.dto.SupplierPaymentResponse;
import lk.timbertrack.procurement.fr45_goods_received.domain.SupplierPayment;
import lk.timbertrack.procurement.fr45_goods_received.repository.SupplierPaymentRepository;
import lk.timbertrack.procurement.fr44_suppliers_purchase_orders.domain.PurchaseOrder;
import org.springframework.stereotype.Service;

@Service
public class SupplierPaymentService extends CrudService<SupplierPayment, SupplierPaymentRequest, SupplierPaymentResponse> {

    private static final Set<String> FILTERS = Set.of(
            "paymentRef", "supplierId", "poId", "paymentDate", "paymentMethod", "status");

    private static final Set<String> SORTS = Set.of(
            "id", "createdAt", "updatedAt", "paymentRef", "supplierId",
            "poId", "paymentDate", "amountLkr", "paymentMethod", "status");

    private static final Set<String> SEARCH = Set.of("paymentRef", "transactionReference");

    private static final Set<String> METHODS = Set.of(
            "BANK_TRANSFER", "CHEQUE", "CASH", "ONLINE_TRANSFER");

    private static final Set<String> STATUSES = Set.of("PENDING", "PAID");

    private final ReferenceGenerator references;
    private final SupplierRepository suppliers;
    private final PurchaseOrderRepository purchaseOrders;

    public SupplierPaymentService(
            SupplierPaymentRepository repository,
            AuditService audit,
            ReferenceGenerator references,
            SupplierRepository suppliers,
            PurchaseOrderRepository purchaseOrders) {
        super(repository, audit);
        this.references = references;
        this.suppliers = suppliers;
        this.purchaseOrders = purchaseOrders;
    }

    @Override
    protected String auditName() {
        return "procurement.supplier_payments";
    }

    @Override
    protected SupplierPayment newEntity() {
        return new SupplierPayment();
    }

    @Override
    protected void apply(SupplierPaymentRequest request, SupplierPayment entity) {
        SupplierPaymentMapper.apply(request, entity);
    }

    @Override
    protected SupplierPaymentResponse toResponse(SupplierPayment entity) {
        return SupplierPaymentMapper.toResponse(entity);
    }

    @Override
    protected Long versionOf(SupplierPaymentRequest request) {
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
    protected void beforeCreate(SupplierPayment entity, SupplierPaymentRequest request) {
        entity.setPaymentRef(references.next("SPAY"));
        validateReferences(entity);
        validatePaymentValues(entity);
    }

    @Override
    protected void beforeUpdate(SupplierPayment entity, SupplierPaymentRequest request) {
        validateReferences(entity);
        validatePaymentValues(entity);
    }

    private void validateReferences(SupplierPayment entity) {
        if (entity.getSupplierId() == null || !suppliers.existsById(entity.getSupplierId())) {
            throw new ApiException(PlatformErrorCode.VALIDATION_FAILED, "A valid supplier is required.");
        }

        if (entity.getPoId() != null) {
            PurchaseOrder po = purchaseOrders.findById(entity.getPoId())
                    .orElseThrow(() -> new ApiException(
                            PlatformErrorCode.VALIDATION_FAILED, "The selected purchase order does not exist."));

            if (!entity.getSupplierId().equals(po.getSupplierId())) {
                throw new ApiException(
                        PlatformErrorCode.VALIDATION_FAILED,
                        "The purchase order does not belong to the selected supplier.");
            }
        }
    }

    private void validatePaymentValues(SupplierPayment entity) {
        if (entity.getPaymentDate() == null || entity.getAmountLkr() == null
                || entity.getAmountLkr().signum() <= 0) {
            throw new ApiException(
                    PlatformErrorCode.VALIDATION_FAILED,
                    "Payment date and a positive payment amount are required.");
        }

        if (!METHODS.contains(entity.getPaymentMethod())) {
            throw new ApiException(PlatformErrorCode.VALIDATION_FAILED, "Invalid payment method.");
        }

        if (!STATUSES.contains(entity.getStatus())) {
            throw new ApiException(PlatformErrorCode.VALIDATION_FAILED, "Invalid payment status.");
        }
    }
}
