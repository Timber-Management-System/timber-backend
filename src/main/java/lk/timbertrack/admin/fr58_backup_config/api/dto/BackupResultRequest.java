package lk.timbertrack.admin.fr58_backup_config.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

/**
 * From the backup container: the result of one dump. id is the requested row, or null for a scheduled (AUTO)
 * backup the container started itself.
 */
public record BackupResultRequest(
        Long id,
        @NotBlank @Pattern(regexp = "SUCCESS|FAILED") String status,
        @Size(max = 300) @Pattern(regexp = "^[A-Za-z0-9._-]*$", message = "plain file name only") String fileName,
        @PositiveOrZero Long sizeBytes,
        @Pattern(regexp = "^[0-9a-f]{64}$") String sha256,
        @Size(max = 2000) String error) {
}
