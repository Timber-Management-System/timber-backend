package lk.timbertrack.sawmill.fr27_machine_usage.service;

import java.util.Set;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.crud.CrudService;
import lk.timbertrack.sawmill.fr27_machine_usage.api.dto.MachineSessionRequest;
import lk.timbertrack.sawmill.fr27_machine_usage.api.dto.MachineSessionResponse;
import lk.timbertrack.sawmill.fr27_machine_usage.domain.MachineSession;
import lk.timbertrack.sawmill.fr27_machine_usage.repository.MachineSessionRepository;
import org.springframework.stereotype.Service;

/**
 * FR-27 Machine usage: business logic for sawmill.machine_sessions.
 * List / get / create / update are handled by {@link CrudService} (paging, filters, version check, audit log).
 * Put the business rules in the hooks and action methods below. See README.md in this folder.
 */
@Service
public class MachineSessionService extends CrudService<MachineSession, MachineSessionRequest, MachineSessionResponse> {

    private static final Set<String> FILTERS = Set.of("machineId", "orderId", "operatorId");
    private static final Set<String> SORTS = Set.of("id", "createdAt", "updatedAt", "machineId", "orderId", "operatorId", "startedAt", "endedAt", "runHours");
    private static final Set<String> SEARCH = Set.of();

    public MachineSessionService(MachineSessionRepository repository, AuditService audit) {
        super(repository, audit);

    }

    @Override
    protected String auditName() {
        return "sawmill.machine_sessions";
    }

    @Override
    protected MachineSession newEntity() {
        return new MachineSession();
    }

    @Override
    protected void apply(MachineSessionRequest request, MachineSession entity) {
        MachineSessionMapper.apply(request, entity);
    }

    @Override
    protected MachineSessionResponse toResponse(MachineSession entity) {
        return MachineSessionMapper.toResponse(entity);
    }

    @Override
    protected Long versionOf(MachineSessionRequest request) {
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
    protected void beforeCreate(MachineSession e, MachineSessionRequest r) {
        // TODO(FR-27): add business checks for a new row here (see README.md in this folder).
    }

    @Override
    protected void beforeUpdate(MachineSession e, MachineSessionRequest r) {
        // TODO(FR-27): block changes that the current status does not allow (for example after approval).
    }


}
