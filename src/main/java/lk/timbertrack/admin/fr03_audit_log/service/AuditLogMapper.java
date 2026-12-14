package lk.timbertrack.admin.fr03_audit_log.service;

import lk.timbertrack.admin.fr03_audit_log.api.dto.AuditLogRequest;
import lk.timbertrack.admin.fr03_audit_log.api.dto.AuditLogResponse;
import lk.timbertrack.admin.fr03_audit_log.domain.AuditLogEntry;

/** Plain Java mapping between AuditLogEntry and its DTOs. Add a field here when you add a column. */
public final class AuditLogMapper {

    private AuditLogMapper() {
    }

    public static AuditLogResponse toResponse(AuditLogEntry e) {
        return new AuditLogResponse(
                e.getId(),
                e.getAt(),
                e.getUserId(),
                e.getIp(),
                e.getAction(),
                e.getEntityType(),
                e.getEntityId(),
                e.getOldValue(),
                e.getNewValue(),
                e.getTraceId(),
                e.getVersion(),
                e.getCreatedAt(),
                e.getCreatedBy(),
                e.getUpdatedAt(),
                e.getUpdatedBy());
    }

    /** Copies the non-null request fields onto the entity (create and partial update). */
    public static void apply(AuditLogRequest r, AuditLogEntry e) {
        if (r.userId() != null) {
            e.setUserId(r.userId());
        }
        if (r.ip() != null) {
            e.setIp(r.ip());
        }
        if (r.action() != null) {
            e.setAction(r.action());
        }
        if (r.entityType() != null) {
            e.setEntityType(r.entityType());
        }
        if (r.entityId() != null) {
            e.setEntityId(r.entityId());
        }
        if (r.oldValue() != null) {
            e.setOldValue(r.oldValue());
        }
        if (r.newValue() != null) {
            e.setNewValue(r.newValue());
        }
        if (r.traceId() != null) {
            e.setTraceId(r.traceId());
        }
    }
}
