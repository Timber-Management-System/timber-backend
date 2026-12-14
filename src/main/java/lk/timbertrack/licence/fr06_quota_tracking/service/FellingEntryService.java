package lk.timbertrack.licence.fr06_quota_tracking.service;

import java.util.Set;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.crud.CrudService;
import lk.timbertrack.licence.fr06_quota_tracking.api.dto.FellingEntryRequest;
import lk.timbertrack.licence.fr06_quota_tracking.api.dto.FellingEntryResponse;
import lk.timbertrack.licence.fr06_quota_tracking.domain.FellingEntry;
import lk.timbertrack.licence.fr06_quota_tracking.repository.FellingEntryRepository;
import org.springframework.stereotype.Service;

/**
 * FR-06 Quota tracking: business logic for licence.felling_entries.
 * List / get / create / update are handled by {@link CrudService} (paging, filters, version check, audit log).
 * Put the business rules in the hooks and action methods below. See README.md in this folder.
 */
@Service
public class FellingEntryService extends CrudService<FellingEntry, FellingEntryRequest, FellingEntryResponse> {

    private static final Set<String> FILTERS = Set.of("permitId", "speciesId", "felledTreeId", "felledOn");
    private static final Set<String> SORTS = Set.of("id", "createdAt", "updatedAt", "permitId", "speciesId", "felledTreeId", "volumeM3", "felledOn");
    private static final Set<String> SEARCH = Set.of();

    public FellingEntryService(FellingEntryRepository repository, AuditService audit) {
        super(repository, audit);

    }

    @Override
    protected String auditName() {
        return "licence.felling_entries";
    }

    @Override
    protected FellingEntry newEntity() {
        return new FellingEntry();
    }

    @Override
    protected void apply(FellingEntryRequest request, FellingEntry entity) {
        FellingEntryMapper.apply(request, entity);
    }

    @Override
    protected FellingEntryResponse toResponse(FellingEntry entity) {
        return FellingEntryMapper.toResponse(entity);
    }

    @Override
    protected Long versionOf(FellingEntryRequest request) {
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
    protected void beforeCreate(FellingEntry e, FellingEntryRequest r) {
        // TODO(FR-06): Before saving: BR-01 PermitQuotaRule (add this entry to used_trees / used_m3 of the matching permit_species_quotas row and fail if it goes over), BR-02 ProtectedSpeciesRule.
    }

    @Override
    protected void beforeUpdate(FellingEntry e, FellingEntryRequest r) {
        // TODO(FR-06): block changes that the current status does not allow (for example after approval).
    }


}
