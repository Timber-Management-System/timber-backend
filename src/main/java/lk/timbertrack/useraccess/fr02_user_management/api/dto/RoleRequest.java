package lk.timbertrack.useraccess.fr02_user_management.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lk.timbertrack.core.web.OnCreate;
import lk.timbertrack.core.web.OnUpdate;

/**
 * Body for create (POST) and update (PUT) of auth.roles.
 * PUT changes only the fields that are not null, and needs the current {@code version} (409 VERSION_CONFLICT if stale).
 * Server-filled fields (status, approvals, totals, audit columns) are not accepted here.
 */
public record RoleRequest(
        @NotBlank(groups = OnCreate.class) @Size(max = 64) String code,
        @Size(max = 255) String name,
        @Size(max = 4000) String description,
        Boolean active,
        @NotNull(groups = OnUpdate.class) Long version) {
}
