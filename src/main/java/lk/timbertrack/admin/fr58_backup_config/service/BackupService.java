package lk.timbertrack.admin.fr58_backup_config.service;

import java.util.Set;
import lk.timbertrack.admin.fr58_backup_config.api.dto.BackupRequest;
import lk.timbertrack.admin.fr58_backup_config.api.dto.BackupResponse;
import lk.timbertrack.admin.fr58_backup_config.domain.Backup;
import lk.timbertrack.admin.fr58_backup_config.repository.BackupRepository;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.crud.CrudService;
import lk.timbertrack.core.security.CurrentUser;
import org.springframework.stereotype.Service;

/**
 * FR-58 Backup and system configuration: business logic for admin.backups.
 * List / get / create / update are handled by {@link CrudService} (paging, filters, version check, audit log).
 * Put the business rules in the hooks and action methods below. See README.md in this folder.
 */
@Service
public class BackupService extends CrudService<Backup, BackupRequest, BackupResponse> {

    private static final Set<String> FILTERS = Set.of("type", "fileName", "sizeBytes", "sha256", "status", "error", "requestedBy");
    private static final Set<String> SORTS = Set.of("id", "createdAt", "updatedAt", "type", "startedAt", "finishedAt", "fileName", "sizeBytes", "sha256", "status", "error", "requestedBy");
    private static final Set<String> SEARCH = Set.of();

    public BackupService(BackupRepository repository, AuditService audit) {
        super(repository, audit);

    }

    @Override
    protected String auditName() {
        return "admin.backups";
    }

    @Override
    protected Backup newEntity() {
        return new Backup();
    }

    @Override
    protected void apply(BackupRequest request, Backup entity) {
        BackupMapper.apply(request, entity);
    }

    @Override
    protected BackupResponse toResponse(Backup entity) {
        return BackupMapper.toResponse(entity);
    }

    @Override
    protected Long versionOf(BackupRequest request) {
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
    protected void beforeCreate(Backup e, BackupRequest r) {
        // TODO(FR-58): add business checks for a new row here (see README.md in this folder).
        e.setRequestedBy(CurrentUser.idOrNull());
    }

    @Override
    protected void beforeUpdate(Backup e, BackupRequest r) {
        // TODO(FR-58): block changes that the current status does not allow (for example after approval).
    }


}
