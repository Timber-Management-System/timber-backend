package lk.timbertrack.finance.fr46_costing.service;

import java.util.Set;

import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.crud.CrudService;
import lk.timbertrack.core.web.ActionRequest;
import lk.timbertrack.core.error.ApiException;
import lk.timbertrack.core.error.PlatformErrorCode;
import lk.timbertrack.finance.fr46_costing.api.dto.CostRateRequest;
import lk.timbertrack.finance.fr46_costing.api.dto.CostRateResponse;
import lk.timbertrack.finance.fr46_costing.domain.CostRate;
import lk.timbertrack.finance.fr46_costing.repository.CostRateRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * FR-46 Costing: business logic for finance.cost_rates.
 *
 * List / get / create / update are handled by CrudService.
 * This service implements FR-46-specific business rules.
 */
@Service
public class CostRateService extends CrudService<CostRate, CostRateRequest, CostRateResponse> {

    private static final Set<String> FILTERS =
            Set.of("rateType", "effectiveFrom", "status", "approvedBy");

    private static final Set<String> SORTS =
            Set.of("id", "createdAt", "updatedAt", "rateType",
                    "value", "effectiveFrom", "status", "approvedBy");

    private static final Set<String> SEARCH = Set.of("rateType");

    private final CostRateRepository costRateRepository;

    public CostRateService(CostRateRepository repository, AuditService audit) {
        super(repository, audit);
        this.costRateRepository = repository;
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

    /**
     * Prevent duplicate cost rates for the same rate type and effective date.
     */
    @Override
    protected void beforeCreate(CostRate e, CostRateRequest r) {

        boolean duplicate = costRateRepository.existsByRateTypeAndEffectiveFrom(
                e.getRateType(),
                e.getEffectiveFrom()
        );

        if (duplicate) {
            throw new ApiException(
                    PlatformErrorCode.DATA_CONFLICT,
                    "A cost rate already exists for this rate type and effective date."
            );
        }
    }

    /**
     * Only PENDING cost rates can be updated.
     * Also prevent duplicate rate type and effective date combinations.
     */
    @Override
    protected void beforeUpdate(CostRate e, CostRateRequest r) {

        if (!"PENDING".equals(e.getStatus())) {
            throw new ApiException(
                    PlatformErrorCode.INVALID_STATUS,
                    "Only PENDING cost rates can be updated."
            );
        }

        boolean duplicate = costRateRepository.existsByRateTypeAndEffectiveFromAndIdNot(
                e.getRateType(),
                e.getEffectiveFrom(),
                e.getId()
        );

        if (duplicate) {
            throw new ApiException(
                    PlatformErrorCode.DATA_CONFLICT,
                    "Another cost rate already exists for this rate type and effective date."
            );
        }
    }

    /**
     * Approve the rate.
     * Status: PENDING -> APPROVED.
     *
     * CrudService.transition() already enforces BR-07 maker-checker
     * and records the approval details.
     */
    @Transactional
    public CostRateResponse approve(Long id, ActionRequest body) {
        return transition(
                id,
                body,
                "approve",
                Set.of("PENDING"),
                "APPROVED",
                true,
                e -> { }
        );
    }

    /**
     * Reject the rate.
     * Status: PENDING -> REJECTED.
     * A rejection reason is required.
     */
    @Transactional
    public CostRateResponse reject(Long id, ActionRequest body) {
        requireReason(body);

        return transition(
                id,
                body,
                "reject",
                Set.of("PENDING"),
                "REJECTED",
                false,
                e -> { }
        );
    }
}
