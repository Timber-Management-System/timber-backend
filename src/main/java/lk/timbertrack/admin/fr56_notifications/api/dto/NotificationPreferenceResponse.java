package lk.timbertrack.admin.fr56_notifications.api.dto;

import java.time.Instant;

/** What the API returns for one admin.notification_preferences row. Secret columns are never included. */
public record NotificationPreferenceResponse(
        Long id,
        Long userId,
        String type,
        Boolean inApp,
        Boolean email,
        Long version,
        Instant createdAt,
        Long createdBy,
        Instant updatedAt,
        Long updatedBy) {
}
