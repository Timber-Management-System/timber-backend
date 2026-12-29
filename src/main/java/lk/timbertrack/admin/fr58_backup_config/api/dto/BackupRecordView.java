package lk.timbertrack.admin.fr58_backup_config.api.dto;

import java.time.Instant;

/**
 * One backup as screen S-23 lists it (frontend BackupRecord). type AUTO, MANUAL or SAFETY; status RUNNING, SUCCESS
 * or FAILED. createdBy is the person who asked for it (null for scheduled backups). restorePending is true while a
 * restore of this backup is waiting for the backup container.
 */
public record BackupRecordView(Long id, String code, Instant createdAt, String type, String status, Long sizeBytes,
        String createdBy, String errorMessage, Instant finishedAt, boolean restorePending, Instant restoredAt) {
}
