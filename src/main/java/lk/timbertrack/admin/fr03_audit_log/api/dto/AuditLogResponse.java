package lk.timbertrack.admin.fr03_audit_log.api.dto;

import com.fasterxml.jackson.databind.JsonNode;
import java.time.Instant;

/** What the API returns for one admin.audit_log row. Secret columns are never included. */
public record AuditLogResponse(
        Long id,
        Instant at,
        Long userId,
        String ip,
        String action,
        String entityType,
        Long entityId,
        JsonNode oldValue,
        JsonNode newValue,
        String traceId,
        Long version,
        Instant createdAt,
        Long createdBy,
        Instant updatedAt,
        Long updatedBy) {
}
