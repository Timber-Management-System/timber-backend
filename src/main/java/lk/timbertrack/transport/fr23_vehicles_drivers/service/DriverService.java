package lk.timbertrack.transport.fr23_vehicles_drivers.service;

import java.util.Set;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.crud.CrudService;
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

    public DriverService(DriverRepository repository, AuditService audit) {
        super(repository, audit);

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
        // TODO(FR-23): add business checks for a new row here (see README.md in this folder).
    }

    @Override
    protected void beforeUpdate(Driver e, DriverRequest r) {
        // TODO(FR-23): block changes that the current status does not allow (for example after approval).
    }


}
