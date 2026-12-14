package lk.timbertrack.admin.fr58_backup_config.api.dto;

import com.fasterxml.jackson.databind.JsonNode;
import java.time.Instant;

/** One settings section (admin.system_settings). */
public record SettingsResponse(String section, JsonNode values, long version, Instant updatedAt) {
}
