package lk.timbertrack.transport.fr23_vehicles_drivers.service;

import java.util.Set;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.crud.CrudService;
import lk.timbertrack.transport.fr23_vehicles_drivers.api.dto.FuelLogRequest;
import lk.timbertrack.transport.fr23_vehicles_drivers.api.dto.FuelLogResponse;
import lk.timbertrack.transport.fr23_vehicles_drivers.domain.FuelLog;
import lk.timbertrack.transport.fr23_vehicles_drivers.repository.FuelLogRepository;
import org.springframework.stereotype.Service;

/**
 * FR-23 Vehicles and drivers: business logic for transport.fuel_logs.
 * List / get / create / update are handled by {@link CrudService} (paging, filters, version check, audit log).
 * Put the business rules in the hooks and action methods below. See README.md in this folder.
 */
@Service
public class FuelLogService extends CrudService<FuelLog, FuelLogRequest, FuelLogResponse> {

    private static final Set<String> FILTERS = Set.of("vehicleId", "tripId", "filledOn", "odometerKm");
    private static final Set<String> SORTS = Set.of("id", "createdAt", "updatedAt", "vehicleId", "tripId", "filledOn", "litres", "costLkr", "odometerKm");
    private static final Set<String> SEARCH = Set.of();

    public FuelLogService(FuelLogRepository repository, AuditService audit) {
        super(repository, audit);

    }

    @Override
    protected String auditName() {
        return "transport.fuel_logs";
    }

    @Override
    protected FuelLog newEntity() {
        return new FuelLog();
    }

    @Override
    protected void apply(FuelLogRequest request, FuelLog entity) {
        FuelLogMapper.apply(request, entity);
    }

    @Override
    protected FuelLogResponse toResponse(FuelLog entity) {
        return FuelLogMapper.toResponse(entity);
    }

    @Override
    protected Long versionOf(FuelLogRequest request) {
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
    protected void beforeCreate(FuelLog e, FuelLogRequest r) {
        // TODO(FR-23): add business checks for a new row here (see README.md in this folder).
    }

    @Override
    protected void beforeUpdate(FuelLog e, FuelLogRequest r) {
        // TODO(FR-23): block changes that the current status does not allow (for example after approval).
    }


}
