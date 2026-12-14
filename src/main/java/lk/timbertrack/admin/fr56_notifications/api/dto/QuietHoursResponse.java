package lk.timbertrack.admin.fr56_notifications.api.dto;

import java.time.Instant;
import java.time.LocalTime;

/** What the API returns for one admin.quiet_hours row. Secret columns are never included. */
public record QuietHoursResponse(
        Long id,
        Long userId,
        LocalTime startTime,
        LocalTime endTime,
        Boolean enabled,
        Long version,
        Instant createdAt,
        Long createdBy,
        Instant updatedAt,
        Long updatedBy) {
}
