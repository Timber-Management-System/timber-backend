package lk.timbertrack.admin.fr58_backup_config.service;

import lk.timbertrack.admin.fr58_backup_config.api.dto.BackupScheduleRequest;
import lk.timbertrack.admin.fr58_backup_config.api.dto.BackupScheduleResponse;
import lk.timbertrack.admin.fr58_backup_config.domain.BackupSchedule;

/** Plain Java mapping between BackupSchedule and its DTOs. Add a field here when you add a column. */
public final class BackupScheduleMapper {

    private BackupScheduleMapper() {
    }

    public static BackupScheduleResponse toResponse(BackupSchedule e) {
        return new BackupScheduleResponse(
                e.getId(),
                e.getCron(),
                e.getKeepDaily(),
                e.getKeepWeekly(),
                e.getKeepMonthly(),
                e.getActive(),
                e.getVersion(),
                e.getCreatedAt(),
                e.getCreatedBy(),
                e.getUpdatedAt(),
                e.getUpdatedBy());
    }

    /** Copies the non-null request fields onto the entity (create and partial update). */
    public static void apply(BackupScheduleRequest r, BackupSchedule e) {
        if (r.cron() != null) {
            e.setCron(r.cron());
        }
        if (r.keepDaily() != null) {
            e.setKeepDaily(r.keepDaily());
        }
        if (r.keepWeekly() != null) {
            e.setKeepWeekly(r.keepWeekly());
        }
        if (r.keepMonthly() != null) {
            e.setKeepMonthly(r.keepMonthly());
        }
        if (r.active() != null) {
            e.setActive(r.active());
        }
    }
}
