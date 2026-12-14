package lk.timbertrack.admin.fr58_backup_config.service;

import java.util.Set;
import lk.timbertrack.admin.fr58_backup_config.api.dto.BackupScheduleRequest;
import lk.timbertrack.admin.fr58_backup_config.api.dto.BackupScheduleResponse;
import lk.timbertrack.admin.fr58_backup_config.domain.BackupSchedule;
import lk.timbertrack.admin.fr58_backup_config.repository.BackupScheduleRepository;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.crud.CrudService;
import org.springframework.stereotype.Service;

/**
 * FR-58 Backup and system configuration: business logic for admin.backup_schedule.
 * List / get / create / update are handled by {@link CrudService} (paging, filters, version check, audit log).
 * Put the business rules in the hooks and action methods below. See README.md in this folder.
 */
@Service
public class BackupScheduleService extends CrudService<BackupSchedule, BackupScheduleRequest, BackupScheduleResponse> {

    private static final Set<String> FILTERS = Set.of("cron", "keepDaily", "keepWeekly", "keepMonthly", "active");
    private static final Set<String> SORTS = Set.of("id", "createdAt", "updatedAt", "cron", "keepDaily", "keepWeekly", "keepMonthly", "active");
    private static final Set<String> SEARCH = Set.of();

    public BackupScheduleService(BackupScheduleRepository repository, AuditService audit) {
        super(repository, audit);

    }

    @Override
    protected String auditName() {
        return "admin.backup_schedule";
    }

    @Override
    protected BackupSchedule newEntity() {
        return new BackupSchedule();
    }

    @Override
    protected void apply(BackupScheduleRequest request, BackupSchedule entity) {
        BackupScheduleMapper.apply(request, entity);
    }

    @Override
    protected BackupScheduleResponse toResponse(BackupSchedule entity) {
        return BackupScheduleMapper.toResponse(entity);
    }

    @Override
    protected Long versionOf(BackupScheduleRequest request) {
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
    protected void beforeCreate(BackupSchedule e, BackupScheduleRequest r) {
        // TODO(FR-58): add business checks for a new row here (see README.md in this folder).
    }

    @Override
    protected void beforeUpdate(BackupSchedule e, BackupScheduleRequest r) {
        // TODO(FR-58): block changes that the current status does not allow (for example after approval).
    }


}
