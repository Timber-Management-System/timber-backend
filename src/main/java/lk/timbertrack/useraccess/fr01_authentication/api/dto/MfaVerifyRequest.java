package lk.timbertrack.useraccess.fr01_authentication.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * POST /api/v1/auth/mfa/verify body. code = 6-digit authenticator code, or a backup code when backupCode is true.
 * trustDevice = skip MFA on this browser for 30 days (FR-01.5).
 */
public record MfaVerifyRequest(@NotBlank @Size(max = 32) String code, Boolean trustDevice, Boolean backupCode) {
}
