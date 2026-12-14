package lk.timbertrack.sales.fr40_credit_control.service;

import java.util.Set;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.crud.CrudService;
import lk.timbertrack.core.security.CurrentUser;
import lk.timbertrack.core.web.ActionRequest;
import lk.timbertrack.sales.fr40_credit_control.api.dto.CreditOverrideRequest;
import lk.timbertrack.sales.fr40_credit_control.api.dto.CreditOverrideResponse;
import lk.timbertrack.sales.fr40_credit_control.domain.CreditOverride;
import lk.timbertrack.sales.fr40_credit_control.repository.CreditOverrideRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * FR-40 Credit control: business logic for sales.credit_overrides.
 * List / get / create / update are handled by {@link CrudService} (paging, filters, version check, audit log).
 * Put the business rules in the hooks and action methods below. See README.md in this folder.
 */
@Service
public class CreditOverrideService extends CrudService<CreditOverride, CreditOverrideRequest, CreditOverrideResponse> {

    private static final Set<String> FILTERS = Set.of("customerId", "orderId", "reason", "status", "requestedBy", "approvedBy");
    private static final Set<String> SORTS = Set.of("id", "createdAt", "updatedAt", "customerId", "orderId", "amountLkr", "reason", "status", "requestedBy", "approvedBy");
    private static final Set<String> SEARCH = Set.of();

    public CreditOverrideService(CreditOverrideRepository repository, AuditService audit) {
        super(repository, audit);

    }

    @Override
    protected String auditName() {
        return "sales.credit_overrides";
    }

    @Override
    protected CreditOverride newEntity() {
        return new CreditOverride();
    }

    @Override
    protected void apply(CreditOverrideRequest request, CreditOverride entity) {
        CreditOverrideMapper.apply(request, entity);
    }

    @Override
    protected CreditOverrideResponse toResponse(CreditOverride entity) {
        return CreditOverrideMapper.toResponse(entity);
    }

    @Override
    protected Long versionOf(CreditOverrideRequest request) {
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
    protected void beforeCreate(CreditOverride e, CreditOverrideRequest r) {
        // TODO(FR-40): add business checks for a new row here (see README.md in this folder).
        e.setRequestedBy(CurrentUser.idOrNull());
    }

    @Override
    protected void beforeUpdate(CreditOverride e, CreditOverrideRequest r) {
        // TODO(FR-40): block changes that the current status does not allow (for example after approval).
    }

    /**
     * Allow one order over the credit limit. BR-07 maker-checker.
     * Status: PENDING -> APPROVED. Records approved_by / approved_at and checks BR-07 (maker cannot approve).
     */
    @Transactional
    public CreditOverrideResponse approve(Long id, ActionRequest body) {
        // TODO(FR-40): call BR-07, BR-08 here before the status changes, then add any extra checks this step needs.
        return transition(id, body, "approve", Set.of("PENDING"), "APPROVED", true, e -> { });
    }

    /**
     * Reject the override.
     * Status: PENDING -> REJECTED.
     */
    @Transactional
    public CreditOverrideResponse reject(Long id, ActionRequest body) {
        requireReason(body);
        // TODO(FR-40): add any extra checks this step needs.
        return transition(id, body, "reject", Set.of("PENDING"), "REJECTED", false, e -> e.setReason(body.reason()));
    }

}
