package lk.timbertrack.admin.fr58_backup_config.api.dto;

import java.time.Instant;

/** What the API returns for one admin.backup_schedule row. Secret columns are never included. */
public record BackupScheduleResponse(
        Long id,
        String cron,
        Integer keepDaily,
        Integer keepWeekly,
        Integer keepMonthly,
        Boolean active,
        Long version,
        Instant createdAt,
        Long createdBy,
        Instant updatedAt,
        Long updatedBy) {
}
