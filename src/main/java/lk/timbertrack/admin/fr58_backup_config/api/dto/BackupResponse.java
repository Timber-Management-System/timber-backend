package lk.timbertrack.admin.fr58_backup_config.api.dto;

import java.time.Instant;

/** What the API returns for one admin.backups row. Secret columns are never included. */
public record BackupResponse(
        Long id,
        String type,
        Instant startedAt,
        Instant finishedAt,
        String fileName,
        Long sizeBytes,
        String sha256,
        String status,
        String error,
        Long requestedBy,
        Long version,
        Instant createdAt,
        Long createdBy,
        Instant updatedAt,
        Long updatedBy) {
}
