package lk.timbertrack.useraccess.fr02_user_management.api.dto;

import java.time.Instant;

/** What the API returns for one auth.roles row. isSystem = built-in role. userCount = users who have it (FR-01.14). */
public record RoleResponse(
        Long id,
        String code,
        String name,
        String description,
        Boolean isSystem,
        Boolean active,
        Boolean mfaRequired,
        Boolean external,
        Long userCount,
        Long version,
        Instant createdAt,
        Long createdBy,
        Instant updatedAt,
        Long updatedBy) {
}
