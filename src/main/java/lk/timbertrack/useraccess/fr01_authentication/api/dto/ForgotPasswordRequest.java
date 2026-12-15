package lk.timbertrack.useraccess.fr01_authentication.api.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** POST /api/v1/auth/password/forgot body. */
public record ForgotPasswordRequest(@NotBlank @Email @Size(max = 254) String email) {
}
