package lk.timbertrack.useraccess.fr02_user_management.service;

import lk.timbertrack.useraccess.fr01_authentication.domain.UserAccount;
import lk.timbertrack.useraccess.fr02_user_management.api.dto.UserRequest;
import lk.timbertrack.useraccess.fr02_user_management.api.dto.UserResponse;

/** Plain Java mapping between UserAccount and its DTOs. Add a field here when you add a column. */
public final class UserMapper {

    private UserMapper() {
    }

    public static UserResponse toResponse(UserAccount e) {
        return new UserResponse(
                e.getId(),
                e.getEmail(),
                e.getFullName(),
                e.getPhone(),
                e.getStatus(),
                e.getCustomerId(),
                e.getMfaRequired(),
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

    /** Copies the non-null request fields onto the entity (create and partial update). */
    public static void apply(UserRequest r, UserAccount e) {
        if (r.email() != null) {
            e.setEmail(r.email());
        }
        if (r.fullName() != null) {
            e.setFullName(r.fullName());
        }
        if (r.phone() != null) {
            e.setPhone(r.phone());
        }
        if (r.customerId() != null) {
            e.setCustomerId(r.customerId());
        }
        if (r.mfaRequired() != null) {
            e.setMfaRequired(r.mfaRequired());
        }
    }
}
