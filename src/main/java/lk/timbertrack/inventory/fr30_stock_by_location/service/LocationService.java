package lk.timbertrack.inventory.fr30_stock_by_location.service;

import java.util.Set;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.crud.CrudService;
import lk.timbertrack.inventory.fr30_stock_by_location.api.dto.LocationRequest;
import lk.timbertrack.inventory.fr30_stock_by_location.api.dto.LocationResponse;
import lk.timbertrack.inventory.fr30_stock_by_location.domain.Location;
import lk.timbertrack.inventory.fr30_stock_by_location.repository.LocationRepository;
import org.springframework.stereotype.Service;

/**
 * FR-30 Stock by location: business logic for inventory.locations.
 * List / get / create / update are handled by {@link CrudService} (paging, filters, version check, audit log).
 * Put the business rules in the hooks and action methods below. See README.md in this folder.
 */
@Service
public class LocationService extends CrudService<Location, LocationRequest, LocationResponse> {

    private static final Set<String> FILTERS = Set.of("code", "name", "type", "parentId", "active");
    private static final Set<String> SORTS = Set.of("id", "createdAt", "updatedAt", "code", "name", "type", "parentId", "active");
    private static final Set<String> SEARCH = Set.of("code", "name");

    public LocationService(LocationRepository repository, AuditService audit) {
        super(repository, audit);

    }

    @Override
    protected String auditName() {
        return "inventory.locations";
    }

    @Override
    protected Location newEntity() {
        return new Location();
    }

    @Override
    protected void apply(LocationRequest request, Location entity) {
        LocationMapper.apply(request, entity);
    }

    @Override
    protected LocationResponse toResponse(Location entity) {
        return LocationMapper.toResponse(entity);
    }

    @Override
    protected Long versionOf(LocationRequest request) {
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
    protected void beforeCreate(Location e, LocationRequest r) {
        // TODO(FR-30): add business checks for a new row here (see README.md in this folder).
    }

    @Override
    protected void beforeUpdate(Location e, LocationRequest r) {
        // TODO(FR-30): block changes that the current status does not allow (for example after approval).
    }


}
