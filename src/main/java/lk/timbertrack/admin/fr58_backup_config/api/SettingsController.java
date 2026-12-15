package lk.timbertrack.admin.fr58_backup_config.api;

import com.fasterxml.jackson.databind.JsonNode;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import lk.timbertrack.admin.fr58_backup_config.api.dto.SettingsResponse;
import lk.timbertrack.admin.fr58_backup_config.service.SettingsService;
import lk.timbertrack.core.security.Action;
import lk.timbertrack.core.security.Area;
import lk.timbertrack.core.security.RequirePermission;
import lk.timbertrack.core.web.ApiPaths;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** FR-58.6 system settings, one JSON document per section (SDD 10.3: GET, PUT /settings/{section}). */
@RestController
@RequestMapping(ApiPaths.V1 + "/settings")
@Tag(name = "FR-58 Backup and system configuration")
public class SettingsController {

    private final SettingsService settings;

    public SettingsController(SettingsService settings) {
        this.settings = settings;
    }

    @GetMapping
    @RequirePermission(area = Area.USERS_SETTINGS, action = Action.READ)
    @Operation(summary = "Every settings section with its version")
    public List<SettingsResponse> list() {
        return settings.list();
    }

    @GetMapping("/{section}")
    @Operation(summary = "One section's values", description = "general: any signed-in user (company name, date format). "
            + "Other sections: USERS_SETTINGS.READ.")
    public JsonNode get(@PathVariable String section) {
        return settings.values(section);
    }

    @PutMapping("/{section}")
    @RequirePermission(area = Area.USERS_SETTINGS, action = Action.UPDATE)
    @Operation(summary = "Save one section", description = "Body: the values, or {\"values\": {...}, \"version\": n} to refuse a "
            + "stale save with 409. general, security, entry and transport are validated.")
    public JsonNode save(@PathVariable String section, @RequestBody JsonNode body) {
        return settings.save(section, body);
    }
}
