package lk.timbertrack.admin.fr58_backup_config.api.dto;

import jakarta.validation.constraints.Size;

/** From the backup container: whether the requested restore of one backup worked. */
public record RestoreResultRequest(boolean success, @Size(max = 2000) String error) {
}
