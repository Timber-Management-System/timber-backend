package lk.timbertrack.procurement.fr44_suppliers_purchase_orders.service;

import java.util.Set;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.crud.CrudService;
import lk.timbertrack.core.web.ActionRequest;
import lk.timbertrack.core.reference.ReferenceGenerator;
import lk.timbertrack.procurement.fr44_suppliers_purchase_orders.api.dto.SupplierRequest;
import lk.timbertrack.procurement.fr44_suppliers_purchase_orders.api.dto.SupplierResponse;
import lk.timbertrack.procurement.fr44_suppliers_purchase_orders.domain.Supplier;
import lk.timbertrack.procurement.fr44_suppliers_purchase_orders.repository.SupplierRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * FR-44 Suppliers and purchase orders: business logic for procurement.suppliers.
 * List / get / create / update are handled by {@link CrudService} (paging, filters, version check, audit log).
 * Put the business rules in the hooks and action methods below. See README.md in this folder.
 */
@Service
public class SupplierService extends CrudService<Supplier, SupplierRequest, SupplierResponse> {

    private static final Set<String> FILTERS = Set.of("supplierCode", "name", "category", "contactName", "phone", "email", "address", "taxNo", "paymentTermsDays", "rating", "status", "blockReason");
    private static final Set<String> SORTS = Set.of("id", "createdAt", "updatedAt", "supplierCode", "name", "category", "contactName", "phone", "email", "address", "taxNo", "paymentTermsDays", "rating", "status", "blockReason");
    private static final Set<String> SEARCH = Set.of("supplierCode", "name", "category");

    private final ReferenceGenerator references;

    public SupplierService(SupplierRepository repository, AuditService audit, ReferenceGenerator references) {
        super(repository, audit);
        this.references = references;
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
    protected void beforeCreate(Supplier e, SupplierRequest r) {
        if (e.getSupplierCode() == null || e.getSupplierCode().isBlank()) {
            e.setSupplierCode(references.next("SUP"));
        }
    }

    @Override
    protected void beforeUpdate(Supplier e, SupplierRequest r) {
        // TODO(FR-44): block changes that the current status does not allow (for example after approval).
    }

    /**
     * Approve the supplier.
     * Status: PENDING / BLOCKED -> APPROVED.
     */
    @Transactional
    public SupplierResponse approve(Long id, ActionRequest body) {
        // TODO(FR-44): add any extra checks this step needs.
        return transition(id, body, "approve", Set.of("PENDING", "BLOCKED"), "APPROVED", false, e -> { });
    }

    /**
     * Block the supplier (store block_reason).
     * Status: PENDING / APPROVED -> BLOCKED.
     */
    @Transactional
    public SupplierResponse block(Long id, ActionRequest body) {
        requireReason(body);
        // TODO(FR-44): add any extra checks this step needs.
        return transition(id, body, "block", Set.of("PENDING", "APPROVED"), "BLOCKED", false, e -> e.setBlockReason(body.reason()));
    }

}
