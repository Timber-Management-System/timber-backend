package lk.timbertrack.useraccess.fr02_user_management.api.dto;

import java.time.Instant;
import java.util.List;

/**
 * What the API returns for one auth.users row. Secret columns (password hash, MFA secret) are never included.
 * role = the main role code (ADMIN if the user has it), roles = every active role code.
 * mfaEnabled = an authenticator app is set up; mfaRequired = the admin requires MFA for this user.
 */
public record UserResponse(
        Long id,
        String email,
        String fullName,
        String employeeId,
        String mobile,
        String siteTeam,
        String language,
        String status,
        Long customerId,
        String role,
        List<String> roles,
        Boolean mfaRequired,
        Boolean mfaEnabled,
        Boolean mustChangePassword,
        Integer failedCount,
        Instant lockedUntil,
        Instant lastLoginAt,
        Instant passwordChanged,
        Long version,
        Instant createdAt,
        Long createdBy,
        Instant updatedAt,
        Long updatedBy) {
}
