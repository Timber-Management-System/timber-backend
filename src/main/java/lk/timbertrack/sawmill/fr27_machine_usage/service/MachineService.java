package lk.timbertrack.sawmill.fr27_machine_usage.service;

import java.util.Set;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.crud.CrudService;
import lk.timbertrack.sawmill.fr27_machine_usage.api.dto.MachineRequest;
import lk.timbertrack.sawmill.fr27_machine_usage.api.dto.MachineResponse;
import lk.timbertrack.sawmill.fr27_machine_usage.domain.Machine;
import lk.timbertrack.sawmill.fr27_machine_usage.repository.MachineRepository;
import org.springframework.stereotype.Service;

/**
 * FR-27 Machine usage: business logic for sawmill.machines.
 * List / get / create / update are handled by {@link CrudService} (paging, filters, version check, audit log).
 * Put the business rules in the hooks and action methods below. See README.md in this folder.
 */
@Service
public class MachineService extends CrudService<Machine, MachineRequest, MachineResponse> {

    private static final Set<String> FILTERS = Set.of("machineCode", "name", "type", "status");
    private static final Set<String> SORTS = Set.of("id", "createdAt", "updatedAt", "machineCode", "name", "type", "capacityM3Hr", "hourlyCost", "status");
    private static final Set<String> SEARCH = Set.of("machineCode", "name");

    public MachineService(MachineRepository repository, AuditService audit) {
        super(repository, audit);

    }

    @Override
    protected String auditName() {
        return "sawmill.machines";
    }

    @Override
    protected Machine newEntity() {
        return new Machine();
    }

    @Override
    protected void apply(MachineRequest request, Machine entity) {
        MachineMapper.apply(request, entity);
    }

    @Override
    protected MachineResponse toResponse(Machine entity) {
        return MachineMapper.toResponse(entity);
    }

    @Override
    protected Long versionOf(MachineRequest request) {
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
    protected void beforeCreate(Machine e, MachineRequest r) {
        // TODO(FR-27): add business checks for a new row here (see README.md in this folder).
    }

    @Override
    protected void beforeUpdate(Machine e, MachineRequest r) {
        // TODO(FR-27): block changes that the current status does not allow (for example after approval).
    }


}
