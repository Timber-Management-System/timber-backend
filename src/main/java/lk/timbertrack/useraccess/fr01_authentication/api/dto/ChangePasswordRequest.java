package lk.timbertrack.useraccess.fr01_authentication.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** POST /api/v1/auth/password/change body. The policy (FR-01.11) is checked by the service: PASSWORD_POLICY. */
public record ChangePasswordRequest(@NotBlank @Size(max = 128) String currentPassword, @NotBlank @Size(max = 128) String newPassword) {
}
