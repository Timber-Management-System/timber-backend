package lk.timbertrack.useraccess.fr01_authentication.api.dto;

import java.util.List;

/**
 * POST /api/v1/auth/mfa/enrol answer, shown once: scan qrCode (a PNG data URI) or type secret into an authenticator
 * app, keep the backup codes, then confirm with POST /auth/mfa/verify.
 */
public record MfaEnrolResponse(String secret, String otpauthUri, String qrCode, List<String> backupCodes) {
}
