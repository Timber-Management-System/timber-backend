package lk.timbertrack.transport.fr23_vehicles_drivers.service;

import java.util.Map;
import java.util.Set;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.crud.CrudService;
import lk.timbertrack.core.error.ApiException;
import lk.timbertrack.core.error.PlatformErrorCode;
import org.springframework.jdbc.core.JdbcTemplate;
import lk.timbertrack.transport.fr23_vehicles_drivers.api.dto.DriverRequest;
import lk.timbertrack.transport.fr23_vehicles_drivers.api.dto.DriverResponse;
import lk.timbertrack.transport.fr23_vehicles_drivers.domain.Driver;
import lk.timbertrack.transport.fr23_vehicles_drivers.repository.DriverRepository;
import org.springframework.stereotype.Service;

/**
 * FR-23 Vehicles and drivers: business logic for transport.drivers.
 * List / get / create / update are handled by {@link CrudService} (paging, filters, version check, audit log).
 * Put the business rules in the hooks and action methods below. See README.md in this folder.
 */
@Service
public class DriverService extends CrudService<Driver, DriverRequest, DriverResponse> {

    private static final Set<String> FILTERS = Set.of("driverCode", "fullName", "licenceNo", "licenceExpires", "phone", "userId", "status");
    private static final Set<String> SORTS = Set.of("id", "createdAt", "updatedAt", "driverCode", "fullName", "licenceNo", "licenceExpires", "phone", "userId", "status");
    private static final Set<String> SEARCH = Set.of("driverCode", "fullName", "licenceNo");

    private final DriverRepository driverRepository;
    private final JdbcTemplate jdbc;

    public DriverService(DriverRepository repository, AuditService audit, JdbcTemplate jdbc) {
        super(repository, audit);
        this.driverRepository = repository;
        this.jdbc = jdbc;
    }

    @Override
    protected String auditName() {
        return "transport.drivers";
    }

    @Override
    protected Driver newEntity() {
        return new Driver();
    }

    @Override
    protected void apply(DriverRequest request, Driver entity) {
        DriverMapper.apply(request, entity);
    }

    @Override
    protected DriverResponse toResponse(Driver entity) {
        return DriverMapper.toResponse(entity);
    }

    @Override
    protected Long versionOf(DriverRequest request) {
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
    protected void beforeCreate(Driver e, DriverRequest r) {
        if (e.getDriverCode() == null || e.getDriverCode().trim().isEmpty()) {
            throw new ApiException(PlatformErrorCode.VALIDATION_FAILED, "Driver code is required", Map.of("field", "driverCode"));
        }
        if (e.getLicenceNo() == null || e.getLicenceNo().trim().isEmpty()) {
            throw new ApiException(PlatformErrorCode.VALIDATION_FAILED, "Licence number is required", Map.of("field", "licenceNo"));
        }
        e.setDriverCode(normalize(e.getDriverCode()));
        e.setLicenceNo(normalize(e.getLicenceNo()));
        if (driverRepository.existsByDriverCodeIgnoreCase(e.getDriverCode())) {
            throw new ApiException(DriverErrorCode.DUPLICATE_DRIVER_CODE, "Driver code " + e.getDriverCode() + " already exists",
                    Map.of("field", "driverCode"));
        }
        if (driverRepository.existsByLicenceNoIgnoreCase(e.getLicenceNo())) {
            throw new ApiException(DriverErrorCode.DUPLICATE_LICENCE_NO, "Licence number " + e.getLicenceNo() + " already exists",
                    Map.of("field", "licenceNo"));
        }
        validateUserAndLicence(e);
    }

    @Override
    protected void beforeUpdate(Driver e, DriverRequest r) {
        if ("INACTIVE".equals(e.getStatus())) {
            throw new ApiException(PlatformErrorCode.INVALID_STATUS, "Inactive drivers cannot be changed");
        }
        if (r.driverCode() != null) {
            String code = normalize(r.driverCode());
            if (code.isEmpty()) {
                throw new ApiException(PlatformErrorCode.VALIDATION_FAILED, "Driver code is required", Map.of("field", "driverCode"));
            }
            e.setDriverCode(code);
            if (driverRepository.existsByDriverCodeIgnoreCaseAndIdNot(code, e.getId())) {
                throw new ApiException(DriverErrorCode.DUPLICATE_DRIVER_CODE, "Driver code " + code + " already exists",
                        Map.of("field", "driverCode"));
            }
        }
        if (r.licenceNo() != null) {
            String licenceNo = normalize(r.licenceNo());
            if (licenceNo.isEmpty()) {
                throw new ApiException(PlatformErrorCode.VALIDATION_FAILED, "Licence number is required", Map.of("field", "licenceNo"));
            }
            e.setLicenceNo(licenceNo);
            if (driverRepository.existsByLicenceNoIgnoreCaseAndIdNot(licenceNo, e.getId())) {
                throw new ApiException(DriverErrorCode.DUPLICATE_LICENCE_NO, "Licence number " + licenceNo + " already exists",
                        Map.of("field", "licenceNo"));
            }
        }
        validateUserAndLicence(e);
    }

    private void validateUserAndLicence(Driver driver) {
        if (driver.getLicenceExpires() != null && driver.getLicenceExpires().isBefore(java.time.LocalDate.now())) {
            throw new ApiException(PlatformErrorCode.INVALID_STATUS, "The driver's licence has expired",
                    Map.of("field", "licenceExpires"));
        }
        if (driver.getUserId() != null) {
            Integer count = jdbc.queryForObject("SELECT count(*) FROM auth.users WHERE id = ?", Integer.class, driver.getUserId());
            if (count == null || count == 0) {
                throw new ApiException(PlatformErrorCode.NOT_FOUND, "User " + driver.getUserId() + " was not found",
                        Map.of("field", "userId"));
            }
        }
    }

    private String normalize(String value) {
        return value == null ? "" : value.trim().replaceAll("\\s+", " ");
    }

}
