package lk.timbertrack.useraccess.fr02_user_management.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * POST /api/v1/users/{id}/reset-password body (FR-02.5, S-18.2).
 * method = link: e-mail a 30-minute reset code. method = temporary: set temporaryPassword now.
 * unlock = also unlock the account. forceChange = the user must change the password at next sign-in
 * (default true for a temporary password).
 */
public record AdminResetPasswordRequest(
        @NotBlank @Pattern(regexp = "link|temporary", message = "must be link or temporary") String method,
        @Size(max = 128) String temporaryPassword,
        Boolean unlock,
        Boolean forceChange) {
}
