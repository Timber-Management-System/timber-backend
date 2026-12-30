package lk.timbertrack.transport.fr23_vehicles_drivers.service;

import java.util.Map;
import java.util.Set;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.crud.CrudService;
import lk.timbertrack.core.error.ApiException;
import lk.timbertrack.core.error.PlatformErrorCode;
import lk.timbertrack.transport.fr23_vehicles_drivers.api.dto.FuelLogRequest;
import lk.timbertrack.transport.fr23_vehicles_drivers.api.dto.FuelLogResponse;
import lk.timbertrack.transport.fr23_vehicles_drivers.domain.FuelLog;
import lk.timbertrack.transport.fr23_vehicles_drivers.repository.FuelLogRepository;
import org.springframework.jdbc.core.JdbcTemplate;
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

    private final JdbcTemplate jdbc;

    public FuelLogService(FuelLogRepository repository, AuditService audit, JdbcTemplate jdbc) {
        super(repository, audit);
        this.jdbc = jdbc;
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
        validateReferences(e);
    }

    @Override
    protected void beforeUpdate(FuelLog e, FuelLogRequest r) {
        validateReferences(e);
    }

    private void validateReferences(FuelLog log) {
        Integer vehicles = jdbc.queryForObject("SELECT count(*) FROM transport.vehicles WHERE id = ?", Integer.class, log.getVehicleId());
        if (vehicles == null || vehicles == 0) {
            throw new ApiException(PlatformErrorCode.NOT_FOUND, "Vehicle " + log.getVehicleId() + " was not found",
                    Map.of("field", "vehicleId"));
        }
        String status = jdbc.queryForObject("SELECT status FROM transport.vehicles WHERE id = ?", String.class, log.getVehicleId());
        if ("RETIRED".equals(status)) {
            throw new ApiException(PlatformErrorCode.INVALID_STATUS, "Fuel cannot be logged for a retired vehicle",
                    Map.of("field", "vehicleId"));
        }
        if (log.getTripId() != null) {
            Integer trips = jdbc.queryForObject("SELECT count(*) FROM transport.trips WHERE id = ?", Integer.class, log.getTripId());
            if (trips == null || trips == 0) {
                throw new ApiException(PlatformErrorCode.NOT_FOUND, "Trip " + log.getTripId() + " was not found",
                        Map.of("field", "tripId"));
            }
            Long tripVehicleId = jdbc.queryForObject("SELECT vehicle_id FROM transport.trips WHERE id = ?", Long.class, log.getTripId());
            if (tripVehicleId != null && !tripVehicleId.equals(log.getVehicleId())) {
                throw new ApiException(PlatformErrorCode.INVALID_STATUS, "The trip vehicle does not match the fuel log vehicle",
                        Map.of("field", "tripId"));
            }
            String tripStatus = jdbc.queryForObject("SELECT status FROM transport.trips WHERE id = ?", String.class, log.getTripId());
            if ("CANCELLED".equals(tripStatus) || "DELIVERED".equals(tripStatus)) {
                throw new ApiException(PlatformErrorCode.INVALID_STATUS, "Fuel cannot be logged for a " + tripStatus.toLowerCase() + " trip",
                        Map.of("field", "tripId"));
            }
        }
    }


}
