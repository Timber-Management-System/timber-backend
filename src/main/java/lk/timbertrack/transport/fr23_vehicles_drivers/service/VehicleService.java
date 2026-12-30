package lk.timbertrack.transport.fr23_vehicles_drivers.service;

import java.util.Map;
import java.util.Set;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.crud.CrudService;
import lk.timbertrack.core.error.ApiException;
import lk.timbertrack.core.error.PlatformErrorCode;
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

    private final VehicleRepository vehicleRepository;

    public VehicleService(VehicleRepository repository, AuditService audit) {
        super(repository, audit);
        this.vehicleRepository = repository;
    }

    @Override
    protected void beforeCreate(Vehicle e, VehicleRequest r) {
        if (e.getRegNo() == null) {
            throw new ApiException(PlatformErrorCode.VALIDATION_FAILED, "Registration number is required", Map.of("field", "regNo"));
        }
        e.setRegNo(normalize(e.getRegNo()));
        if (e.getRegNo().isEmpty()) {
            throw new ApiException(PlatformErrorCode.VALIDATION_FAILED, "Registration number is required", Map.of("field", "regNo"));
        }
        validateExpiryDates(e);
        if (vehicleRepository.existsByRegNoIgnoreCase(e.getRegNo())) {
            throw new ApiException(VehicleErrorCode.DUPLICATE_REG_NO, "Vehicle registration " + e.getRegNo() + " already exists",
                    Map.of("field", "regNo"));
        }
    }

    @Override
    protected void beforeUpdate(Vehicle e, VehicleRequest r) {
        if ("RETIRED".equals(e.getStatus())) {
            throw new ApiException(PlatformErrorCode.INVALID_STATUS, "Retired vehicles cannot be changed");
        }
        if (r.regNo() != null) {
            String regNo = normalize(r.regNo());
            if (regNo.isEmpty()) {
                throw new ApiException(PlatformErrorCode.VALIDATION_FAILED, "Registration number is required", Map.of("field", "regNo"));
            }
            e.setRegNo(regNo);
            if (vehicleRepository.existsByRegNoIgnoreCaseAndIdNot(regNo, e.getId())) {
                throw new ApiException(VehicleErrorCode.DUPLICATE_REG_NO, "Vehicle registration " + regNo + " already exists",
                        Map.of("field", "regNo"));
            }
        }
        validateExpiryDates(e);
    }

    private void validateExpiryDates(Vehicle vehicle) {
        if (vehicle.getInsuranceExpires() != null && vehicle.getInsuranceExpires().isBefore(java.time.LocalDate.now())) {
            throw new ApiException(PlatformErrorCode.INVALID_STATUS, "Vehicle insurance has expired", Map.of("field", "insuranceExpires"));
        }
        if (vehicle.getRevenueLicExpires() != null && vehicle.getRevenueLicExpires().isBefore(java.time.LocalDate.now())) {
            throw new ApiException(PlatformErrorCode.INVALID_STATUS, "Vehicle revenue licence has expired", Map.of("field", "revenueLicExpires"));
        }
    }

    private String normalize(String value) {
        return value == null ? "" : value.trim().replaceAll("\\s+", " ");
    }

}
