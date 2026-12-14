package lk.timbertrack.finance.fr46_costing.service;

import java.util.Set;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.crud.CrudService;
import lk.timbertrack.core.web.ActionRequest;
import lk.timbertrack.finance.fr46_costing.api.dto.CostRateRequest;
import lk.timbertrack.finance.fr46_costing.api.dto.CostRateResponse;
import lk.timbertrack.finance.fr46_costing.domain.CostRate;
import lk.timbertrack.finance.fr46_costing.repository.CostRateRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * FR-46 Costing: business logic for finance.cost_rates.
 * List / get / create / update are handled by {@link CrudService} (paging, filters, version check, audit log).
 * Put the business rules in the hooks and action methods below. See README.md in this folder.
 */
@Service
public class CostRateService extends CrudService<CostRate, CostRateRequest, CostRateResponse> {

    private static final Set<String> FILTERS = Set.of("rateType", "effectiveFrom", "status", "approvedBy");
    private static final Set<String> SORTS = Set.of("id", "createdAt", "updatedAt", "rateType", "value", "effectiveFrom", "status", "approvedBy");
    private static final Set<String> SEARCH = Set.of("rateType");

    public CostRateService(CostRateRepository repository, AuditService audit) {
        super(repository, audit);

    }

    @Override
    protected String auditName() {
        return "finance.cost_rates";
    }

    @Override
    protected CostRate newEntity() {
        return new CostRate();
    }

    @Override
    protected void apply(CostRateRequest request, CostRate entity) {
        CostRateMapper.apply(request, entity);
    }

    @Override
    protected CostRateResponse toResponse(CostRate entity) {
        return CostRateMapper.toResponse(entity);
    }

    @Override
    protected Long versionOf(CostRateRequest request) {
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
    protected void beforeCreate(CostRate e, CostRateRequest r) {
        // TODO(FR-46): add business checks for a new row here (see README.md in this folder).
    }

    @Override
    protected void beforeUpdate(CostRate e, CostRateRequest r) {
        // TODO(FR-46): block changes that the current status does not allow (for example after approval).
    }

    /**
     * Approve the rate. BR-07 maker-checker.
     * Status: PENDING -> APPROVED. Records approved_by / approved_at and checks BR-07 (maker cannot approve).
     */
    @Transactional
    public CostRateResponse approve(Long id, ActionRequest body) {
        // TODO(FR-46): call BR-07 here before the status changes, then add any extra checks this step needs.
        return transition(id, body, "approve", Set.of("PENDING"), "APPROVED", true, e -> { });
    }

    /**
     * Reject the rate.
     * Status: PENDING -> REJECTED.
     */
    @Transactional
    public CostRateResponse reject(Long id, ActionRequest body) {
        requireReason(body);
        // TODO(FR-46): add any extra checks this step needs.
        return transition(id, body, "reject", Set.of("PENDING"), "REJECTED", false, e -> { });
    }

}
