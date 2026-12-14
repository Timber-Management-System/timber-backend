package lk.timbertrack.transport.fr23_vehicles_drivers.service;

import java.util.Set;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.crud.CrudService;
import lk.timbertrack.transport.fr23_vehicles_drivers.api.dto.VehicleRequest;
import lk.timbertrack.transport.fr23_vehicles_drivers.api.dto.VehicleResponse;
import lk.timbertrack.transport.fr23_vehicles_drivers.domain.Vehicle;
import lk.timbertrack.transport.fr23_vehicles_drivers.repository.VehicleRepository;
import org.springframework.stereotype.Service;

/**
 * FR-23 Vehicles and drivers: business logic for transport.vehicles.
 * List / get / create / update are handled by {@link CrudService} (paging, filters, version check, audit log).
 * Put the business rules in the hooks and action methods below. See README.md in this folder.
 */
@Service
public class VehicleService extends CrudService<Vehicle, VehicleRequest, VehicleResponse> {

    private static final Set<String> FILTERS = Set.of("regNo", "type", "ownership", "insuranceExpires", "revenueLicExpires", "status");
    private static final Set<String> SORTS = Set.of("id", "createdAt", "updatedAt", "regNo", "type", "capacityM3", "ownership", "insuranceExpires", "revenueLicExpires", "status");
    private static final Set<String> SEARCH = Set.of("regNo", "type");

    public VehicleService(VehicleRepository repository, AuditService audit) {
        super(repository, audit);

    }

    @Override
    protected String auditName() {
        return "transport.vehicles";
    }

    @Override
    protected Vehicle newEntity() {
        return new Vehicle();
    }

    @Override
    protected void apply(VehicleRequest request, Vehicle entity) {
        VehicleMapper.apply(request, entity);
    }

    @Override
    protected VehicleResponse toResponse(Vehicle entity) {
        return VehicleMapper.toResponse(entity);
    }

    @Override
    protected Long versionOf(VehicleRequest request) {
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
    protected void beforeCreate(Vehicle e, VehicleRequest r) {
        // TODO(FR-23): add business checks for a new row here (see README.md in this folder).
    }

    @Override
    protected void beforeUpdate(Vehicle e, VehicleRequest r) {
        // TODO(FR-23): block changes that the current status does not allow (for example after approval).
    }


}
