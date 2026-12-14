package lk.timbertrack.sales.fr37_pricing.service;

import java.util.Set;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.crud.CrudService;
import lk.timbertrack.core.web.ActionRequest;
import lk.timbertrack.sales.fr37_pricing.api.dto.PriceListRequest;
import lk.timbertrack.sales.fr37_pricing.api.dto.PriceListResponse;
import lk.timbertrack.sales.fr37_pricing.domain.PriceList;
import lk.timbertrack.sales.fr37_pricing.repository.PriceListRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * FR-37 Pricing: business logic for sales.price_lists.
 * List / get / create / update are handled by {@link CrudService} (paging, filters, version check, audit log).
 * Put the business rules in the hooks and action methods below. See README.md in this folder.
 */
@Service
public class PriceListService extends CrudService<PriceList, PriceListRequest, PriceListResponse> {

    private static final Set<String> FILTERS = Set.of("speciesId", "grade", "size", "effectiveFrom", "status", "approvedBy");
    private static final Set<String> SORTS = Set.of("id", "createdAt", "updatedAt", "speciesId", "grade", "size", "pricePerM3", "maxDiscountPct", "effectiveFrom", "status", "approvedBy");
    private static final Set<String> SEARCH = Set.of("grade", "size");

    public PriceListService(PriceListRepository repository, AuditService audit) {
        super(repository, audit);

    }

    @Override
    protected String auditName() {
        return "sales.price_lists";
    }

    @Override
    protected PriceList newEntity() {
        return new PriceList();
    }

    @Override
    protected void apply(PriceListRequest request, PriceList entity) {
        PriceListMapper.apply(request, entity);
    }

    @Override
    protected PriceListResponse toResponse(PriceList entity) {
        return PriceListMapper.toResponse(entity);
    }

    @Override
    protected Long versionOf(PriceListRequest request) {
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
    protected void beforeCreate(PriceList e, PriceListRequest r) {
        // TODO(FR-37): add business checks for a new row here (see README.md in this folder).
    }

    @Override
    protected void beforeUpdate(PriceList e, PriceListRequest r) {
        // TODO(FR-37): block changes that the current status does not allow (for example after approval).
    }

    /**
     * Send the price for approval.
     * Status: DRAFT / REJECTED -> PENDING.
     */
    @Transactional
    public PriceListResponse submit(Long id, ActionRequest body) {
        // TODO(FR-37): add any extra checks this step needs.
        return transition(id, body, "submit", Set.of("DRAFT", "REJECTED"), "PENDING", false, e -> { });
    }

    /**
     * Approve the price. BR-07 maker-checker.
     * Status: PENDING -> APPROVED. Records approved_by / approved_at and checks BR-07 (maker cannot approve).
     */
    @Transactional
    public PriceListResponse approve(Long id, ActionRequest body) {
        // TODO(FR-37): call BR-07 here before the status changes, then add any extra checks this step needs.
        return transition(id, body, "approve", Set.of("PENDING"), "APPROVED", true, e -> { });
    }

    /**
     * Reject the price.
     * Status: PENDING -> REJECTED.
     */
    @Transactional
    public PriceListResponse reject(Long id, ActionRequest body) {
        requireReason(body);
        // TODO(FR-37): add any extra checks this step needs.
        return transition(id, body, "reject", Set.of("PENDING"), "REJECTED", false, e -> { });
    }

}
