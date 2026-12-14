package lk.timbertrack.admin.fr58_backup_config.api.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import lk.timbertrack.core.web.OnCreate;
import lk.timbertrack.core.web.OnUpdate;

/**
 * Body for create (POST) and update (PUT) of admin.backups.
 * PUT changes only the fields that are not null, and needs the current {@code version} (409 VERSION_CONFLICT if stale).
 * Server-filled fields (status, approvals, totals, audit columns) are not accepted here.
 */
public record BackupRequest(
        @Size(max = 64) String type,
        Instant startedAt,
        Instant finishedAt,
        @Size(max = 255) String fileName,
        Long sizeBytes,
        @Size(min = 64, max = 64) String sha256,
        @Size(max = 4000) String error,
        @NotNull(groups = OnUpdate.class) Long version) {
}
