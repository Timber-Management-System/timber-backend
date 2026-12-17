package lk.timbertrack.finance.fr49_profitability.service;

import java.math.BigDecimal;
import java.util.Set;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.crud.CrudService;
import lk.timbertrack.core.error.ApiException;
import lk.timbertrack.core.error.PlatformErrorCode;
import lk.timbertrack.finance.fr49_profitability.api.dto.MarginSettingRequest;
import lk.timbertrack.finance.fr49_profitability.api.dto.MarginSettingResponse;
import lk.timbertrack.finance.fr49_profitability.domain.MarginSetting;
import lk.timbertrack.finance.fr49_profitability.repository.MarginSettingRepository;
import org.springframework.stereotype.Service;

/**
 * FR-49 Profitability: business logic for finance.margin_settings.
 * List / get / create / update are handled by {@link CrudService} (paging, filters, version check, audit log).
 * Put the business rules in the hooks and action methods below. See README.md in this folder.
 */
@Service
public class MarginSettingService extends CrudService<MarginSetting, MarginSettingRequest, MarginSettingResponse> {

    private static final Set<String> FILTERS = Set.of("effectiveFrom");
    private static final Set<String> SORTS = Set.of("id", "createdAt", "updatedAt", "targetMarginPct", "warningMarginPct", "effectiveFrom");
    private static final Set<String> SEARCH = Set.of();

    public MarginSettingService(MarginSettingRepository repository, AuditService audit) {
        super(repository, audit);

    }

    @Override
    protected String auditName() {
        return "finance.margin_settings";
    }

    @Override
    protected MarginSetting newEntity() {
        return new MarginSetting();
    }

    @Override
    protected void apply(MarginSettingRequest request, MarginSetting entity) {
        MarginSettingMapper.apply(request, entity);
    }

    @Override
    protected MarginSettingResponse toResponse(MarginSetting entity) {
        return MarginSettingMapper.toResponse(entity);
    }

    @Override
    protected Long versionOf(MarginSettingRequest request) {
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
    protected void beforeCreate(MarginSetting e, MarginSettingRequest r) {
        check(e);
    }

    @Override
    protected void beforeUpdate(MarginSetting e, MarginSettingRequest r) {
        check(e);
    }

    /** Target and floor between 0 and 100 %, the floor not above the target, and a start date. */
    private static void check(MarginSetting e) {
        BigDecimal target = e.getTargetMarginPct();
        BigDecimal floor = e.getWarningMarginPct();
        BigDecimal hundred = BigDecimal.valueOf(100);
        if (target == null || floor == null || e.getEffectiveFrom() == null || target.signum() < 0 || floor.signum() < 0
                || target.compareTo(hundred) > 0 || floor.compareTo(target) > 0) {
            throw new ApiException(PlatformErrorCode.VALIDATION_FAILED,
                    "targetMarginPct and warningMarginPct must be 0-100 with the warning not above the target, and effectiveFrom is required");
        }
    }


}
