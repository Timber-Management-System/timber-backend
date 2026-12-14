package lk.timbertrack.useraccess.fr02_user_management.api.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
import lk.timbertrack.core.web.OnCreate;
import lk.timbertrack.core.web.OnUpdate;

/**
 * Body for create (POST) and update (PUT) of auth.users.
 * PUT changes only the fields that are not null, and needs the current {@code version} (409 VERSION_CONFLICT if stale).
 * Server-filled fields (status, approvals, totals, audit columns) are not accepted here.
 */
public record UserRequest(
        @NotBlank(groups = OnCreate.class) @Email @Size(max = 254) String email,
        @NotBlank(groups = OnCreate.class) @Size(max = 255) String fullName,
        @Size(max = 32) String phone,
        Long customerId,
        Boolean mfaRequired,
        @Size(min = 12, max = 128) String password,
        List<Long> roleIds,
        @NotNull(groups = OnUpdate.class) Long version) {
}
