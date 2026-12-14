package lk.timbertrack.finance.fr47_wages.service;

import java.util.Set;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.crud.CrudService;
import lk.timbertrack.finance.fr47_wages.api.dto.WorkerRequest;
import lk.timbertrack.finance.fr47_wages.api.dto.WorkerResponse;
import lk.timbertrack.finance.fr47_wages.domain.Worker;
import lk.timbertrack.finance.fr47_wages.repository.WorkerRepository;
import org.springframework.stereotype.Service;

/**
 * FR-47 Wages: business logic for finance.workers.
 * List / get / create / update are handled by {@link CrudService} (paging, filters, version check, audit log).
 * Put the business rules in the hooks and action methods below. See README.md in this folder.
 */
@Service
public class WorkerService extends CrudService<Worker, WorkerRequest, WorkerResponse> {

    private static final Set<String> FILTERS = Set.of("workerCode", "fullName", "teamId", "role", "bankName", "status");
    private static final Set<String> SORTS = Set.of("id", "createdAt", "updatedAt", "workerCode", "fullName", "teamId", "role", "dailyRate", "overtimeRate", "bankName", "status");
    private static final Set<String> SEARCH = Set.of("workerCode", "fullName");

    public WorkerService(WorkerRepository repository, AuditService audit) {
        super(repository, audit);

    }

    @Override
    protected String auditName() {
        return "finance.workers";
    }

    @Override
    protected Worker newEntity() {
        return new Worker();
    }

    @Override
    protected void apply(WorkerRequest request, Worker entity) {
        WorkerMapper.apply(request, entity);
    }

    @Override
    protected WorkerResponse toResponse(Worker entity) {
        return WorkerMapper.toResponse(entity);
    }

    @Override
    protected Long versionOf(WorkerRequest request) {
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
    protected void beforeCreate(Worker e, WorkerRequest r) {
        // TODO(FR-47): add business checks for a new row here (see README.md in this folder).
    }

    @Override
    protected void beforeUpdate(Worker e, WorkerRequest r) {
        // TODO(FR-47): block changes that the current status does not allow (for example after approval).
    }


}
