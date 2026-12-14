package lk.timbertrack.sawmill.fr27_machine_usage.service;

import java.util.Set;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.crud.CrudService;
import lk.timbertrack.sawmill.fr27_machine_usage.api.dto.MachineDowntimeRequest;
import lk.timbertrack.sawmill.fr27_machine_usage.api.dto.MachineDowntimeResponse;
import lk.timbertrack.sawmill.fr27_machine_usage.domain.MachineDowntime;
import lk.timbertrack.sawmill.fr27_machine_usage.repository.MachineDowntimeRepository;
import org.springframework.stereotype.Service;

/**
 * FR-27 Machine usage: business logic for sawmill.machine_downtime.
 * List / get / create / update are handled by {@link CrudService} (paging, filters, version check, audit log).
 * Put the business rules in the hooks and action methods below. See README.md in this folder.
 */
@Service
public class MachineDowntimeService extends CrudService<MachineDowntime, MachineDowntimeRequest, MachineDowntimeResponse> {

    private static final Set<String> FILTERS = Set.of("machineId", "reasonCode", "note");
    private static final Set<String> SORTS = Set.of("id", "createdAt", "updatedAt", "machineId", "startedAt", "endedAt", "reasonCode", "note");
    private static final Set<String> SEARCH = Set.of("reasonCode");

    public MachineDowntimeService(MachineDowntimeRepository repository, AuditService audit) {
        super(repository, audit);

    }

    @Override
    protected String auditName() {
        return "sawmill.machine_downtime";
    }

    @Override
    protected MachineDowntime newEntity() {
        return new MachineDowntime();
    }

    @Override
    protected void apply(MachineDowntimeRequest request, MachineDowntime entity) {
        MachineDowntimeMapper.apply(request, entity);
    }

    @Override
    protected MachineDowntimeResponse toResponse(MachineDowntime entity) {
        return MachineDowntimeMapper.toResponse(entity);
    }

    @Override
    protected Long versionOf(MachineDowntimeRequest request) {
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
    protected void beforeCreate(MachineDowntime e, MachineDowntimeRequest r) {
        // TODO(FR-27): add business checks for a new row here (see README.md in this folder).
    }

    @Override
    protected void beforeUpdate(MachineDowntime e, MachineDowntimeRequest r) {
        // TODO(FR-27): block changes that the current status does not allow (for example after approval).
    }


}
