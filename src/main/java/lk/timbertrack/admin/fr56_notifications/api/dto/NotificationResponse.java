package lk.timbertrack.admin.fr56_notifications.api.dto;

import java.time.Instant;

/** What the API returns for one admin.notifications row. Secret columns are never included. */
public record NotificationResponse(
        Long id,
        Long userId,
        String type,
        String severity,
        String title,
        String body,
        String link,
        String sourceType,
        Long sourceId,
        Instant readAt,
        Instant emailedAt,
        Long version,
        Instant createdAt,
        Long createdBy,
        Instant updatedAt,
        Long updatedBy) {
}
