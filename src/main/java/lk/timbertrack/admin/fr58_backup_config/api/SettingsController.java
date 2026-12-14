package lk.timbertrack.admin.fr58_backup_config.api;

import lk.timbertrack.admin.fr58_backup_config.api.dto.SettingsResponse;
import lk.timbertrack.admin.fr58_backup_config.api.dto.SettingsUpdateRequest;
import lk.timbertrack.admin.fr58_backup_config.service.SettingsService;
import lk.timbertrack.core.security.Action;
import lk.timbertrack.core.security.Area;
import lk.timbertrack.core.security.RequirePermission;
import lk.timbertrack.core.web.ApiPaths;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** FR-58 system settings sections: company, security, notifications, transport, entry, files. */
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
    @Operation(summary = "All settings sections")
    public List<SettingsResponse> list() {
        return settings.list();
    }

    @GetMapping("/{section}")
    @RequirePermission(area = Area.USERS_SETTINGS, action = Action.READ)
    @Operation(summary = "One settings section")
    public SettingsResponse get(@PathVariable String section) {
        return settings.get(section);
    }

    @PutMapping("/{section}")
    @RequirePermission(area = Area.USERS_SETTINGS, action = Action.UPDATE)
    @Operation(summary = "Replace one settings section (send the version you loaded)")
    public SettingsResponse update(@PathVariable String section, @Valid @RequestBody SettingsUpdateRequest body) {
        return settings.update(section, body);
    }
}
