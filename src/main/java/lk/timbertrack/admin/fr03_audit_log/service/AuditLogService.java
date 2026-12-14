package lk.timbertrack.admin.fr03_audit_log.service;

import java.time.Instant;
import java.util.Set;
import lk.timbertrack.admin.fr03_audit_log.api.dto.AuditLogRequest;
import lk.timbertrack.admin.fr03_audit_log.api.dto.AuditLogResponse;
import lk.timbertrack.admin.fr03_audit_log.domain.AuditLogEntry;
import lk.timbertrack.admin.fr03_audit_log.repository.AuditLogEntryRepository;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.crud.CrudService;
import org.springframework.stereotype.Service;

/**
 * FR-03 Audit log: business logic for admin.audit_log.
 * List / get / create / update are handled by {@link CrudService} (paging, filters, version check, audit log).
 * Put the business rules in the hooks and action methods below. See README.md in this folder.
 */
@Service
public class AuditLogService extends CrudService<AuditLogEntry, AuditLogRequest, AuditLogResponse> {

    private static final Set<String> FILTERS = Set.of("userId", "ip", "action", "entityType", "entityId", "traceId");
    private static final Set<String> SORTS = Set.of("id", "createdAt", "updatedAt", "at", "userId", "ip", "action", "entityType", "entityId", "traceId");
    private static final Set<String> SEARCH = Set.of("action", "entityType");

    public AuditLogService(AuditLogEntryRepository repository, AuditService audit) {
        super(repository, audit);

    }

    @Override
    protected String auditName() {
        return "admin.audit_log";
    }

    @Override
    protected AuditLogEntry newEntity() {
        return new AuditLogEntry();
    }

    @Override
    protected void apply(AuditLogRequest request, AuditLogEntry entity) {
        AuditLogMapper.apply(request, entity);
    }

    @Override
    protected AuditLogResponse toResponse(AuditLogEntry entity) {
        return AuditLogMapper.toResponse(entity);
    }

    @Override
    protected Long versionOf(AuditLogRequest request) {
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
    protected void beforeCreate(AuditLogEntry e, AuditLogRequest r) {
        // TODO(FR-03): add business checks for a new row here (see README.md in this folder).
        if (e.getAt() == null) {
            e.setAt(Instant.now());
        }
    }

    @Override
    protected void beforeUpdate(AuditLogEntry e, AuditLogRequest r) {
        // TODO(FR-03): block changes that the current status does not allow (for example after approval).
    }


}
