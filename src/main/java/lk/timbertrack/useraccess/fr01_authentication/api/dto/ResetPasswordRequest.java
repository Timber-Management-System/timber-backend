package lk.timbertrack.useraccess.fr01_authentication.api.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** POST /api/v1/auth/password/reset body: the e-mail, the 6-digit code from the e-mail and the new password. */
public record ResetPasswordRequest(
        @NotBlank @Email @Size(max = 254) String email,
        @NotBlank @Size(max = 16) String code,
        @NotBlank @Size(max = 128) String newPassword) {
}
