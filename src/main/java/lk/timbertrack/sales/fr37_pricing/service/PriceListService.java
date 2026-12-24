package lk.timbertrack.sales.fr37_pricing.service;

import org.springframework.jdbc.core.JdbcTemplate;
import lk.timbertrack.core.time.CompanyClock;
import lk.timbertrack.core.error.PlatformErrorCode;
import lk.timbertrack.core.error.ApiException;
import java.util.Locale;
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

    private final JdbcTemplate jdbc;

    public PriceListService(JdbcTemplate jdbc, PriceListRepository repository, AuditService audit) {
        super(repository, audit);
        this.jdbc = jdbc;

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
        check(e);
    }

    @Override
    protected void beforeUpdate(PriceList e, PriceListRequest r) {
        // An approved price is never changed: a new row replaces it when approved (BR-09).
        if (!Set.of("DRAFT", "REJECTED").contains(e.getStatus())) {
            throw new ApiException(PlatformErrorCode.INVALID_STATUS,
                    "A " + e.getStatus().toLowerCase(Locale.ROOT) + " price cannot be edited. Add a new price instead.");
        }
        check(e);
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
        PriceListResponse approved = transition(id, body, "approve", Set.of("PENDING"), "APPROVED", true, e -> { });
        // A price that is already in effect replaces the older approved price of the same product.
        jdbc.update("""
                UPDATE sales.price_lists old SET status = 'RETIRED', version = old.version + 1, updated_at = now()
                  FROM sales.price_lists new
                 WHERE new.id = ? AND old.id <> new.id AND old.status = 'APPROVED'
                   AND new.effective_from <= ? AND old.effective_from <= new.effective_from
                   AND old.species_id = new.species_id AND old.grade = new.grade AND old.size = new.size
                """, id, java.sql.Date.valueOf(CompanyClock.today()));
        return approved;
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


    /** Takes a price out of use. Prices are never deleted (BR-09). */
    @Transactional
    public PriceListResponse retire(Long id, ActionRequest body) {
        return transition(id, body, "retire", Set.of("DRAFT", "PENDING", "REJECTED", "APPROVED"), "RETIRED", false, e -> { });
    }

    private static void check(PriceList e) {
        if (e.getSpeciesId() == null || e.getGrade() == null || e.getGrade().isBlank() || e.getSize() == null
                || e.getSize().isBlank() || e.getEffectiveFrom() == null) {
            throw new ApiException(PlatformErrorCode.VALIDATION_FAILED, "Give the species, grade, size and effective date.");
        }
        if (e.getPricePerM3() == null || e.getPricePerM3().signum() <= 0) {
            throw new ApiException(PlatformErrorCode.VALIDATION_FAILED, "The price must be more than 0.");
        }
        if (e.getMaxDiscountPct() != null && e.getMaxDiscountPct().compareTo(java.math.BigDecimal.valueOf(100)) > 0) {
            throw new ApiException(PlatformErrorCode.VALIDATION_FAILED, "The discount cannot be more than 100%.");
        }
    }
}
