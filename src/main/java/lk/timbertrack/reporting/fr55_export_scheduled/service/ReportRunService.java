package lk.timbertrack.reporting.fr55_export_scheduled.service;

import java.util.Set;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.crud.CrudService;
import lk.timbertrack.core.security.CurrentUser;
import lk.timbertrack.reporting.fr55_export_scheduled.api.dto.ReportRunRequest;
import lk.timbertrack.reporting.fr55_export_scheduled.api.dto.ReportRunResponse;
import lk.timbertrack.reporting.fr55_export_scheduled.domain.ReportRun;
import lk.timbertrack.reporting.fr55_export_scheduled.repository.ReportRunRepository;
import org.springframework.stereotype.Service;

/**
 * FR-55 Export and scheduled reports: business logic for reporting.report_runs.
 * List / get / create / update are handled by {@link CrudService} (paging, filters, version check, audit log).
 * Put the business rules in the hooks and action methods below. See README.md in this folder.
 */
@Service
public class ReportRunService extends CrudService<ReportRun, ReportRunRequest, ReportRunResponse> {

    private static final Set<String> FILTERS = Set.of("scheduleId", "reportCode", "requestedBy", "status", "fileId", "rowCount", "attempts", "error");
    private static final Set<String> SORTS = Set.of("id", "createdAt", "updatedAt", "scheduleId", "reportCode", "requestedBy", "scheduledFor", "startedAt", "finishedAt", "status", "fileId", "rowCount", "attempts", "error");
    private static final Set<String> SEARCH = Set.of("reportCode");

    public ReportRunService(ReportRunRepository repository, AuditService audit) {
        super(repository, audit);

    }

    @Override
    protected String auditName() {
        return "reporting.report_runs";
    }

    @Override
    protected ReportRun newEntity() {
        return new ReportRun();
    }

    @Override
    protected void apply(ReportRunRequest request, ReportRun entity) {
        ReportRunMapper.apply(request, entity);
    }

    @Override
    protected ReportRunResponse toResponse(ReportRun entity) {
        return ReportRunMapper.toResponse(entity);
    }

    @Override
    protected Long versionOf(ReportRunRequest request) {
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
    protected void beforeCreate(ReportRun e, ReportRunRequest r) {
        // TODO(FR-55): add business checks for a new row here (see README.md in this folder).
        e.setRequestedBy(CurrentUser.idOrNull());
    }

    @Override
    protected void beforeUpdate(ReportRun e, ReportRunRequest r) {
        // TODO(FR-55): block changes that the current status does not allow (for example after approval).
    }


}
