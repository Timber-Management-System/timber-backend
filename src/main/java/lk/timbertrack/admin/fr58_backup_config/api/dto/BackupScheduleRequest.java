package lk.timbertrack.admin.fr58_backup_config.api.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import lk.timbertrack.core.web.OnCreate;
import lk.timbertrack.core.web.OnUpdate;

/**
 * Body for create (POST) and update (PUT) of admin.backup_schedule.
 * PUT changes only the fields that are not null, and needs the current {@code version} (409 VERSION_CONFLICT if stale).
 * Server-filled fields (status, approvals, totals, audit columns) are not accepted here.
 */
public record BackupScheduleRequest(
        @Size(max = 255) String cron,
        @PositiveOrZero Integer keepDaily,
        @PositiveOrZero Integer keepWeekly,
        @PositiveOrZero Integer keepMonthly,
        Boolean active,
        @NotNull(groups = OnUpdate.class) Long version) {
}
