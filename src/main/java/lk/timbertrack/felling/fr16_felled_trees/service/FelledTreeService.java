package lk.timbertrack.felling.fr16_felled_trees.service;

import java.util.Set;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.crud.CrudService;
import lk.timbertrack.felling.fr16_felled_trees.api.dto.FelledTreeRequest;
import lk.timbertrack.felling.fr16_felled_trees.api.dto.FelledTreeResponse;
import lk.timbertrack.felling.fr16_felled_trees.domain.FelledTree;
import lk.timbertrack.felling.fr16_felled_trees.repository.FelledTreeRepository;
import org.springframework.stereotype.Service;

/**
 * FR-16 Felled trees: business logic for felling.felled_trees.
 * List / get / create / update are handled by {@link CrudService} (paging, filters, version check, audit log).
 * Put the business rules in the hooks and action methods below. See README.md in this folder.
 */
@Service
public class FelledTreeService extends CrudService<FelledTree, FelledTreeRequest, FelledTreeResponse> {

    private static final Set<String> FILTERS = Set.of("workOrderId", "treeId", "speciesId", "felledOn", "clientUuid");
    private static final Set<String> SORTS = Set.of("id", "createdAt", "updatedAt", "workOrderId", "treeId", "speciesId", "felledOn", "stumpDiamCm", "totalVolumeM3", "latitude", "longitude", "clientUuid");
    private static final Set<String> SEARCH = Set.of();

    public FelledTreeService(FelledTreeRepository repository, AuditService audit) {
        super(repository, audit);

    }

    @Override
    protected String auditName() {
        return "felling.felled_trees";
    }

    @Override
    protected FelledTree newEntity() {
        return new FelledTree();
    }

    @Override
    protected void apply(FelledTreeRequest request, FelledTree entity) {
        FelledTreeMapper.apply(request, entity);
    }

    @Override
    protected FelledTreeResponse toResponse(FelledTree entity) {
        return FelledTreeMapper.toResponse(entity);
    }

    @Override
    protected Long versionOf(FelledTreeRequest request) {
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
    protected void beforeCreate(FelledTree e, FelledTreeRequest r) {
        // TODO(FR-16): On create: BR-10 EntryDeadlineRule on felled_on; BR-01 add the volume to the permit quota (FR-06 service); mark the site.trees row FELLED.
    }

    @Override
    protected void beforeUpdate(FelledTree e, FelledTreeRequest r) {
        // TODO(FR-16): block changes that the current status does not allow (for example after approval).
    }


}
