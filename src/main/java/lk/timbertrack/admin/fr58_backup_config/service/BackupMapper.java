package lk.timbertrack.admin.fr58_backup_config.service;

import lk.timbertrack.admin.fr58_backup_config.api.dto.BackupRequest;
import lk.timbertrack.admin.fr58_backup_config.api.dto.BackupResponse;
import lk.timbertrack.admin.fr58_backup_config.domain.Backup;

/** Plain Java mapping between Backup and its DTOs. Add a field here when you add a column. */
public final class BackupMapper {

    private BackupMapper() {
    }

    public static BackupResponse toResponse(Backup e) {
        return new BackupResponse(
                e.getId(),
                e.getType(),
                e.getStartedAt(),
                e.getFinishedAt(),
                e.getFileName(),
                e.getSizeBytes(),
                e.getSha256(),
                e.getStatus(),
                e.getError(),
                e.getRequestedBy(),
                e.getVersion(),
                e.getCreatedAt(),
                e.getCreatedBy(),
                e.getUpdatedAt(),
                e.getUpdatedBy());
    }

    /** Copies the non-null request fields onto the entity (create and partial update). */
    public static void apply(BackupRequest r, Backup e) {
        if (r.type() != null) {
            e.setType(r.type());
        }
        if (r.startedAt() != null) {
            e.setStartedAt(r.startedAt());
        }
        if (r.finishedAt() != null) {
            e.setFinishedAt(r.finishedAt());
        }
        if (r.fileName() != null) {
            e.setFileName(r.fileName());
        }
        if (r.sizeBytes() != null) {
            e.setSizeBytes(r.sizeBytes());
        }
        if (r.sha256() != null) {
            e.setSha256(r.sha256());
        }
        if (r.error() != null) {
            e.setError(r.error());
        }
    }
}
