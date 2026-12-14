package lk.timbertrack.useraccess.fr01_authentication.api.dto;

import java.util.List;

/**
 * The signed-in user. permissions use the form "AREA:ACTION", for example "TRANSPORT:UPDATE".
 * The frontend hides buttons with these, but the server always checks again (@RequirePermission).
 */
public record MeResponse(Long id, String email, String fullName, Long customerId, List<String> roles, List<String> permissions) {
}
