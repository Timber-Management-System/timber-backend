package lk.timbertrack.finance.fr49_profitability.service;

import java.util.Set;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.crud.CrudService;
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
        // TODO(FR-49): add business checks for a new row here (see README.md in this folder).
    }

    @Override
    protected void beforeUpdate(MarginSetting e, MarginSettingRequest r) {
        // TODO(FR-49): block changes that the current status does not allow (for example after approval).
    }


}
