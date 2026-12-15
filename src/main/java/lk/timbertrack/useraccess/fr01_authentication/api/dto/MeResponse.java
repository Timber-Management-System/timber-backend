package lk.timbertrack.useraccess.fr01_authentication.api.dto;

import java.util.List;

/**
 * The signed-in user (FR-01.8). permissions use the form "AREA:ACTION", for example "TRANSPORT:UPDATE".
 * role is the main role (ADMIN if the user has it), roles lists every active role.
 * mfaSetupRequired = the role or the user needs MFA but no authenticator is set up yet (POST /auth/mfa/enrol).
 * The frontend hides buttons with these, but the server always checks again (@RequirePermission).
 */
public record MeResponse(
        Long id,
        String email,
        String fullName,
        String employeeId,
        String siteTeam,
        String language,
        Long customerId,
        String role,
        List<String> roles,
        List<String> permissions,
        Boolean mfaEnabled,
        Boolean mfaSetupRequired,
        Boolean mustChangePassword) {
}
