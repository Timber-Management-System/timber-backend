package lk.timbertrack.useraccess.fr02_user_management.api.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lk.timbertrack.core.web.OnUpdate;

/**
 * Body for create (POST) and update (PUT) of auth.roles.
 * PUT changes only the fields that are not null, and needs the current {@code version} (409 VERSION_CONFLICT if stale).
 * Create: send code, or only name and the code is made from it (FIELD_SUPERVISOR from "Field supervisor").
 * copyFrom = the code of a role whose permissions are copied to the new role (FR-01.25).
 * Built-in roles keep their code and cannot be deactivated.
 */
public record RoleRequest(
        @Size(max = 64) String code,
        @Size(max = 255) String name,
        @Size(max = 4000) String description,
        Boolean active,
        Boolean mfaRequired,
        Boolean external,
        @Size(max = 64) String copyFrom,
        @NotNull(groups = OnUpdate.class) Long version) {
}
