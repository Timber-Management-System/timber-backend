package lk.timbertrack.useraccess.fr02_user_management.api.dto;

import java.time.Instant;

/** What the API returns for one auth.roles row. Secret columns are never included. */
public record RoleResponse(
        Long id,
        String code,
        String name,
        String description,
        Boolean isSystem,
        Boolean active,
        Long version,
        Instant createdAt,
        Long createdBy,
        Instant updatedAt,
        Long updatedBy) {
}
