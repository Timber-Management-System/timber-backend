package lk.timbertrack.useraccess.fr02_user_management.service;

import java.util.List;
import lk.timbertrack.useraccess.fr01_authentication.domain.UserAccount;
import lk.timbertrack.useraccess.fr02_user_management.api.dto.UserRequest;
import lk.timbertrack.useraccess.fr02_user_management.api.dto.UserResponse;

/** Plain Java mapping between UserAccount and its DTOs. Add a field here when you add a column. */
public final class UserMapper {

    private UserMapper() {
    }

    public static UserResponse toResponse(UserAccount e, List<String> roles, boolean mfaEnabled) {
        String role = roles.contains("ADMIN") ? "ADMIN" : roles.isEmpty() ? null : roles.get(0);
        return new UserResponse(
                e.getId(),
                e.getEmail(),
                e.getFullName(),
                e.getEmployeeId(),
                e.getPhone(),
                e.getSiteTeam(),
                e.getLanguage(),
                e.getStatus(),
                e.getCustomerId(),
                role,
                roles,
                e.getMfaRequired(),
                mfaEnabled,
                e.getMustChangePassword(),
                e.getFailedCount(),
                e.getLockedUntil(),
                e.getLastLoginAt(),
                e.getPasswordChanged(),
                e.getVersion(),
                e.getCreatedAt(),
                e.getCreatedBy(),
                e.getUpdatedAt(),
                e.getUpdatedBy());
    }

    /** Copies the non-null request fields onto the entity (create and partial update). Blank text clears optional fields. */
    public static void apply(UserRequest r, UserAccount e) {
        if (r.email() != null) {
            e.setEmail(r.email().trim());
        }
        if (r.fullName() != null) {
            e.setFullName(r.fullName().trim());
        }
        if (r.employeeId() != null) {
            e.setEmployeeId(blankToNull(r.employeeId()));
        }
        if (r.mobile() != null) {
            e.setPhone(blankToNull(r.mobile()));
        }
        if (r.siteTeam() != null) {
            e.setSiteTeam(blankToNull(r.siteTeam()));
        }
        if (r.language() != null) {
            e.setLanguage(r.language());
        }
        if (r.customerId() != null) {
            e.setCustomerId(r.customerId());
        }
        if (r.mfaRequired() != null) {
            e.setMfaRequired(r.mfaRequired());
        }
    }

    static String blankToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
