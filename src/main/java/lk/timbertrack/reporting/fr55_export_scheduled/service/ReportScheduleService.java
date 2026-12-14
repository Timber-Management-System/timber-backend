package lk.timbertrack.reporting.fr55_export_scheduled.service;

import java.util.Set;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.crud.CrudService;
import lk.timbertrack.reporting.fr55_export_scheduled.api.dto.ReportScheduleRequest;
import lk.timbertrack.reporting.fr55_export_scheduled.api.dto.ReportScheduleResponse;
import lk.timbertrack.reporting.fr55_export_scheduled.domain.ReportSchedule;
import lk.timbertrack.reporting.fr55_export_scheduled.repository.ReportScheduleRepository;
import org.springframework.stereotype.Service;

/**
 * FR-55 Export and scheduled reports: business logic for reporting.report_schedules.
 * List / get / create / update are handled by {@link CrudService} (paging, filters, version check, audit log).
 * Put the business rules in the hooks and action methods below. See README.md in this folder.
 */
@Service
public class ReportScheduleService extends CrudService<ReportSchedule, ReportScheduleRequest, ReportScheduleResponse> {

    private static final Set<String> FILTERS = Set.of("name", "reportCode", "frequency", "dayOfWeek", "dayOfMonth", "format", "ownerId", "active");
    private static final Set<String> SORTS = Set.of("id", "createdAt", "updatedAt", "name", "reportCode", "frequency", "runTime", "dayOfWeek", "dayOfMonth", "format", "ownerId", "active", "nextRunAt");
    private static final Set<String> SEARCH = Set.of("name", "reportCode");

    public ReportScheduleService(ReportScheduleRepository repository, AuditService audit) {
        super(repository, audit);

    }

    @Override
    protected String auditName() {
        return "reporting.report_schedules";
    }

    @Override
    protected ReportSchedule newEntity() {
        return new ReportSchedule();
    }

    @Override
    protected void apply(ReportScheduleRequest request, ReportSchedule entity) {
        ReportScheduleMapper.apply(request, entity);
    }

    @Override
    protected ReportScheduleResponse toResponse(ReportSchedule entity) {
        return ReportScheduleMapper.toResponse(entity);
    }

    @Override
    protected Long versionOf(ReportScheduleRequest request) {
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
    protected void beforeCreate(ReportSchedule e, ReportScheduleRequest r) {
        // TODO(FR-55): add business checks for a new row here (see README.md in this folder).
    }

    @Override
    protected void beforeUpdate(ReportSchedule e, ReportScheduleRequest r) {
        // TODO(FR-55): block changes that the current status does not allow (for example after approval).
    }


}
