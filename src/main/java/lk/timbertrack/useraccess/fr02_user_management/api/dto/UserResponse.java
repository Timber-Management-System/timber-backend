package lk.timbertrack.useraccess.fr02_user_management.api.dto;

import java.time.Instant;

/** What the API returns for one auth.users row. Secret columns are never included. */
public record UserResponse(
        Long id,
        String email,
        String fullName,
        String phone,
        String status,
        Long customerId,
        Boolean mfaRequired,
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
