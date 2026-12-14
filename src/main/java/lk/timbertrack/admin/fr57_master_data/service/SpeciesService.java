package lk.timbertrack.admin.fr57_master_data.service;

import java.util.Set;
import lk.timbertrack.admin.fr57_master_data.api.dto.SpeciesRequest;
import lk.timbertrack.admin.fr57_master_data.api.dto.SpeciesResponse;
import lk.timbertrack.admin.fr57_master_data.domain.Species;
import lk.timbertrack.admin.fr57_master_data.repository.SpeciesRepository;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.crud.CrudService;
import org.springframework.stereotype.Service;

/**
 * FR-57 Master data: business logic for admin.species.
 * List / get / create / update are handled by {@link CrudService} (paging, filters, version check, audit log).
 * Put the business rules in the hooks and action methods below. See README.md in this folder.
 */
@Service
public class SpeciesService extends CrudService<Species, SpeciesRequest, SpeciesResponse> {

    private static final Set<String> FILTERS = Set.of("code", "commonName", "scientificName", "localName", "active");
    private static final Set<String> SORTS = Set.of("id", "createdAt", "updatedAt", "code", "commonName", "scientificName", "localName", "densityKgM3", "active");
    private static final Set<String> SEARCH = Set.of("code", "commonName", "scientificName", "localName");

    public SpeciesService(SpeciesRepository repository, AuditService audit) {
        super(repository, audit);

    }

    @Override
    protected String auditName() {
        return "admin.species";
    }

    @Override
    protected Species newEntity() {
        return new Species();
    }

    @Override
    protected void apply(SpeciesRequest request, Species entity) {
        SpeciesMapper.apply(request, entity);
    }

    @Override
    protected SpeciesResponse toResponse(Species entity) {
        return SpeciesMapper.toResponse(entity);
    }

    @Override
    protected Long versionOf(SpeciesRequest request) {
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
    protected void beforeCreate(Species e, SpeciesRequest r) {
        // TODO(FR-57): add business checks for a new row here (see README.md in this folder).
    }

    @Override
    protected void beforeUpdate(Species e, SpeciesRequest r) {
        // TODO(FR-57): block changes that the current status does not allow (for example after approval).
    }


}
