package lk.timbertrack.procurement.fr44_suppliers_purchase_orders.service;

import java.util.Set;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.crud.CrudService;
import lk.timbertrack.core.error.ApiException;
import lk.timbertrack.core.error.PlatformErrorCode;
import lk.timbertrack.core.web.ActionRequest;
import lk.timbertrack.procurement.fr44_suppliers_purchase_orders.api.dto.SupplierRequest;
import lk.timbertrack.procurement.fr44_suppliers_purchase_orders.api.dto.SupplierResponse;
import lk.timbertrack.procurement.fr44_suppliers_purchase_orders.domain.Supplier;
import lk.timbertrack.procurement.fr44_suppliers_purchase_orders.repository.SupplierRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SupplierService extends CrudService<Supplier, SupplierRequest, SupplierResponse> {

    private static final Set<String> FILTERS = Set.of(
            "supplierCode", "name", "category", "contactName", "phone", "email",
            "address", "taxNo", "paymentTermsDays", "rating", "status", "blockReason");

    private static final Set<String> SORTS = Set.of(
            "id", "createdAt", "updatedAt", "supplierCode", "name", "category",
            "contactName", "phone", "email", "address", "taxNo",
            "paymentTermsDays", "rating", "status", "blockReason");

    private static final Set<String> SEARCH = Set.of("supplierCode", "name", "category");

    private final SupplierRepository supplierRepository;

    public SupplierService(SupplierRepository repository, AuditService audit) {
        super(repository, audit);
        this.supplierRepository = repository;
    }

    @Override
    protected String auditName() {
        return "procurement.suppliers";
    }

    @Override
    protected Supplier newEntity() {
        return new Supplier();
    }

    @Override
    protected void apply(SupplierRequest request, Supplier entity) {
        SupplierMapper.apply(request, entity);
    }

    @Override
    protected SupplierResponse toResponse(Supplier entity) {
        return SupplierMapper.toResponse(entity);
    }

    @Override
    protected Long versionOf(SupplierRequest request) {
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
    protected void beforeCreate(Supplier entity, SupplierRequest request) {
        String code = entity.getSupplierCode();

        if (code == null || code.isBlank()) {
            throw new ApiException(
                    PlatformErrorCode.VALIDATION_FAILED,
                    "Supplier code is required.");
        }

        if (supplierRepository.existsBySupplierCode(code)) {
            throw new ApiException(
                    PlatformErrorCode.DATA_CONFLICT,
                    "A supplier with this supplier code already exists.");
        }

        entity.setSupplierCode(code.trim());
        entity.setStatus("PENDING");
        entity.setBlockReason(null);
    }

    @Override
    protected void beforeUpdate(Supplier entity, SupplierRequest request) {
        if (!"PENDING".equals(entity.getStatus())) {
            throw new ApiException(
                    PlatformErrorCode.INVALID_STATUS,
                    "Only PENDING suppliers can be updated.");
        }

        if (request.supplierCode() != null) {
            String code = request.supplierCode().trim();

            if (code.isBlank()) {
                throw new ApiException(
                        PlatformErrorCode.VALIDATION_FAILED,
                        "Supplier code cannot be blank.");
            }

            if (supplierRepository.existsBySupplierCodeAndIdNot(code, entity.getId())) {
                throw new ApiException(
                        PlatformErrorCode.DATA_CONFLICT,
                        "A supplier with this supplier code already exists.");
            }

            entity.setSupplierCode(code);
        }
    }

    /**
     * Approve the supplier.
     * Status: PENDING / BLOCKED -> APPROVED.
     */
    @Transactional
    public SupplierResponse approve(Long id, ActionRequest body) {
        return transition(
                id,
                body,
                "approve",
                Set.of("PENDING", "BLOCKED"),
                "APPROVED",
                false,
                entity -> entity.setBlockReason(null));
    }

    /**
     * Block the supplier and store the supplied reason.
     * Status: PENDING / APPROVED -> BLOCKED.
     */
    @Transactional
    public SupplierResponse block(Long id, ActionRequest body) {
        requireReason(body);

        return transition(
                id,
                body,
                "block",
                Set.of("PENDING", "APPROVED"),
                "BLOCKED",
                false,
                entity -> entity.setBlockReason(body.reason().trim()));
    }
}
