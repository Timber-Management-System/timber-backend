package lk.timbertrack.admin.fr58_backup_config.api.dto;

import com.fasterxml.jackson.databind.JsonNode;
import jakarta.validation.constraints.NotNull;

/** PUT /api/v1/settings/{section}: the whole new JSON for the section and the version you loaded. */
public record SettingsUpdateRequest(@NotNull JsonNode values, @NotNull Long version) {
}
