package lk.timbertrack.admin.fr03_audit_log.api.dto;

import com.fasterxml.jackson.databind.JsonNode;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lk.timbertrack.core.web.OnCreate;
import lk.timbertrack.core.web.OnUpdate;

/**
 * Body for create (POST) and update (PUT) of admin.audit_log.
 * PUT changes only the fields that are not null, and needs the current {@code version} (409 VERSION_CONFLICT if stale).
 * Server-filled fields (status, approvals, totals, audit columns) are not accepted here.
 */
public record AuditLogRequest(
        Long userId,
        String ip,
        @Size(max = 64) String action,
        @Size(max = 64) String entityType,
        Long entityId,
        JsonNode oldValue,
        JsonNode newValue,
        @Size(max = 255) String traceId,
        @NotNull(groups = OnUpdate.class) Long version) {
}
