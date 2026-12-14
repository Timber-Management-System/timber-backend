package lk.timbertrack.useraccess.fr02_user_management.api.dto;

import java.time.Instant;

/** What the API returns for one auth.role_permissions row. Secret columns are never included. */
public record RolePermissionResponse(
        Long id,
        Long roleId,
        String area,
        Boolean canCreate,
        Boolean canRead,
        Boolean canUpdate,
        Boolean canApprove,
        Long version,
        Instant createdAt,
        Long createdBy,
        Instant updatedAt,
        Long updatedBy) {
}
