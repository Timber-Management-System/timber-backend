package lk.timbertrack.licence.fr06_quota_tracking.service;

import java.util.Set;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.crud.CrudService;
import lk.timbertrack.licence.fr05_felling_permit.domain.PermitSpeciesQuota;
import lk.timbertrack.licence.fr05_felling_permit.repository.PermitSpeciesQuotaRepository;
import lk.timbertrack.licence.fr06_quota_tracking.api.dto.QuotaRequest;
import lk.timbertrack.licence.fr06_quota_tracking.api.dto.QuotaResponse;
import org.springframework.stereotype.Service;

/**
 * FR-06 Quota tracking: business logic for licence.permit_species_quotas.
 * List / get / create / update are handled by {@link CrudService} (paging, filters, version check, audit log).
 * Put the business rules in the hooks and action methods below. See README.md in this folder.
 */
@Service
public class QuotaService extends CrudService<PermitSpeciesQuota, QuotaRequest, QuotaResponse> {

    private static final Set<String> FILTERS = Set.of("permitId", "speciesId", "quotaTrees", "usedTrees");
    private static final Set<String> SORTS = Set.of("id", "createdAt", "updatedAt", "permitId", "speciesId", "quotaTrees", "quotaM3", "usedTrees", "usedM3");
    private static final Set<String> SEARCH = Set.of();

    public QuotaService(PermitSpeciesQuotaRepository repository, AuditService audit) {
        super(repository, audit);

    }

    @Override
    protected String auditName() {
        return "licence.permit_species_quotas";
    }

    @Override
    protected PermitSpeciesQuota newEntity() {
        return new PermitSpeciesQuota();
    }

    @Override
    protected void apply(QuotaRequest request, PermitSpeciesQuota entity) {
        QuotaMapper.apply(request, entity);
    }

    @Override
    protected QuotaResponse toResponse(PermitSpeciesQuota entity) {
        return QuotaMapper.toResponse(entity);
    }

    @Override
    protected Long versionOf(QuotaRequest request) {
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
    protected void beforeCreate(PermitSpeciesQuota e, QuotaRequest r) {
        // TODO(FR-06): add business checks for a new row here (see README.md in this folder).
    }

    @Override
    protected void beforeUpdate(PermitSpeciesQuota e, QuotaRequest r) {
        // TODO(FR-06): block changes that the current status does not allow (for example after approval).
    }


}
