package lk.timbertrack.admin.fr58_backup_config.api.dto;

import java.time.Instant;

/** FR-58.1 summary cards: last backup, next run, retention and storage used. */
public record BackupSummaryView(Instant lastBackupAt, String lastBackupStatus, Instant nextBackupAt, int retentionDays,
        Instant oldestBackupAt, long storageUsedBytes, long storageLimitBytes) {
}
