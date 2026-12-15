package lk.timbertrack.admin.fr03_audit_log.api.dto;

import java.time.Instant;
import java.util.List;

/**
 * One audit log entry as the FR-03 screen shows it (timber-frontend docs/api/audit-log.md).
 * action is one of CREATE, UPDATE, DELETE, APPROVE, LOGIN; detail keeps the exact stored action (for example SUBMIT).
 */
public record AuditEntryResponse(
        Long id,
        Instant createdAt,
        String userName,
        String userRole,
        String ipAddress,
        String module,
        String recordType,
        String recordId,
        String action,
        String detail,
        String summary,
        List<AuditChange> changes,
        String reason) {

    /** One changed field: old and new value as text (null when absent). */
    public record AuditChange(String field, String oldValue, String newValue) {
    }
}
