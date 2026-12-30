package lk.timbertrack.transport.fr23_vehicles_drivers.service;

import java.util.Map;
import java.util.Set;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.crud.CrudService;
import lk.timbertrack.core.error.ApiException;
import lk.timbertrack.core.error.PlatformErrorCode;
import lk.timbertrack.transport.fr23_vehicles_drivers.api.dto.MaintenanceLogRequest;
import lk.timbertrack.transport.fr23_vehicles_drivers.api.dto.MaintenanceLogResponse;
import lk.timbertrack.transport.fr23_vehicles_drivers.domain.MaintenanceLog;
import lk.timbertrack.transport.fr23_vehicles_drivers.repository.MaintenanceLogRepository;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

/**
 * FR-23 Vehicles and drivers: business logic for transport.maintenance_logs.
 * List / get / create / update are handled by {@link CrudService} (paging, filters, version check, audit log).
 * Put the business rules in the hooks and action methods below. See README.md in this folder.
 */
@Service
public class MaintenanceLogService extends CrudService<MaintenanceLog, MaintenanceLogRequest, MaintenanceLogResponse> {

    private static final Set<String> FILTERS = Set.of("vehicleId", "serviceDate", "type", "description", "odometerKm", "nextDueOn");
    private static final Set<String> SORTS = Set.of("id", "createdAt", "updatedAt", "vehicleId", "serviceDate", "type", "description", "costLkr", "odometerKm", "nextDueOn");
    private static final Set<String> SEARCH = Set.of("type", "description");

    private final JdbcTemplate jdbc;

    public MaintenanceLogService(MaintenanceLogRepository repository, AuditService audit, JdbcTemplate jdbc) {
        super(repository, audit);
        this.jdbc = jdbc;
    }

    @Override
    protected String auditName() {
        return "transport.maintenance_logs";
    }

    @Override
    protected MaintenanceLog newEntity() {
        return new MaintenanceLog();
    }

    @Override
    protected void apply(MaintenanceLogRequest request, MaintenanceLog entity) {
        MaintenanceLogMapper.apply(request, entity);
    }

    @Override
    protected MaintenanceLogResponse toResponse(MaintenanceLog entity) {
        return MaintenanceLogMapper.toResponse(entity);
    }

    @Override
    protected Long versionOf(MaintenanceLogRequest request) {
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
    protected void beforeCreate(MaintenanceLog e, MaintenanceLogRequest r) {
        validateVehicleAndDates(e);
    }

    @Override
    protected void beforeUpdate(MaintenanceLog e, MaintenanceLogRequest r) {
        validateVehicleAndDates(e);
    }

    private void validateVehicleAndDates(MaintenanceLog log) {
        Integer vehicles = jdbc.queryForObject("SELECT count(*) FROM transport.vehicles WHERE id = ?", Integer.class, log.getVehicleId());
        if (vehicles == null || vehicles == 0) {
            throw new ApiException(PlatformErrorCode.NOT_FOUND, "Vehicle " + log.getVehicleId() + " was not found",
                    Map.of("field", "vehicleId"));
        }
        if (log.getServiceDate() != null && log.getNextDueOn() != null && log.getNextDueOn().isBefore(log.getServiceDate())) {
            throw new ApiException(PlatformErrorCode.INVALID_STATUS, "Next due date cannot be before the service date",
                    Map.of("field", "nextDueOn"));
        }
    }


}
