package lk.timbertrack.useraccess.fr02_user_management.api.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;
import lk.timbertrack.core.web.OnCreate;
import lk.timbertrack.core.web.OnUpdate;

/**
 * Body for create (POST) and update (PUT) of auth.users (S-01.6 Add / edit user).
 * PUT changes only the fields that are not null, and needs the current {@code version} (409 VERSION_CONFLICT if stale).
 * An empty string clears employeeId, mobile or siteTeam.
 * role = one role code (the form's role picker); roleIds = several roles by id. role wins if both are sent.
 * password is only for create: an admin sets a password later with POST /users/{id}/reset-password.
 * sendInvite = e-mail a 24-hour code to set the first password (FR-02.3). active = false creates or moves the user
 * to DEACTIVATED.
 */
public record UserRequest(
        @NotBlank(groups = OnCreate.class) @Email @Size(max = 254) String email,
        @NotBlank(groups = OnCreate.class) @Size(max = 255) String fullName,
        @Size(max = 32) String employeeId,
        @Size(max = 32) @JsonAlias("phone") String mobile,
        @Size(max = 100) String siteTeam,
        @Pattern(regexp = "en|si|ta", message = "must be en, si or ta") String language,
        Long customerId,
        @JsonAlias("requireMfa") Boolean mfaRequired,
        @Size(max = 128) String password,
        @Size(max = 64) String role,
        List<Long> roleIds,
        Boolean active,
        Boolean sendInvite,
        Boolean forcePasswordChange,
        @NotNull(groups = OnUpdate.class) Long version) {
}
