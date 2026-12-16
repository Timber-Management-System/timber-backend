package lk.timbertrack.admin.fr58_backup_config.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** FR-58.3: the administrator types their password again and the word RESTORE. */
public record RestoreRequest(@NotBlank @Size(max = 200) String password, @NotBlank @Size(max = 20) String confirmation) {
}
