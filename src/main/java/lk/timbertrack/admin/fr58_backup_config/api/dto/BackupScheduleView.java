package lk.timbertrack.admin.fr58_backup_config.api.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

/** FR-58.5: the nightly backup schedule (frontend BackupSchedule). time is "HH:mm" in Asia/Colombo. */
public record BackupScheduleView(
        boolean enabled,
        @NotNull @Pattern(regexp = "^([01]\\d|2[0-3]):[0-5]\\d$", message = "must be HH:mm") String time,
        @Min(1) @Max(3650) int retentionDays,
        @NotNull @Pattern(regexp = "LOCAL|CLOUD") String storageLocation,
        boolean notifyOnFailure) {
}
