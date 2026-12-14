package lk.timbertrack.admin.fr58_backup_config.api;

import com.fasterxml.jackson.databind.JsonNode;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lk.timbertrack.admin.fr58_backup_config.service.BackupConfigExtrasService;
import lk.timbertrack.core.security.Action;
import lk.timbertrack.core.security.Area;
import lk.timbertrack.core.security.RequirePermission;
import lk.timbertrack.core.web.ApiPaths;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** FR-58 Backup and system configuration: report, search, print and workflow endpoints (see BackupConfigExtrasService). */
@RestController
@RequestMapping(ApiPaths.V1)
@Tag(name = "FR-58 Backup and system configuration")
public class BackupConfigExtrasController {

    private final BackupConfigExtrasService service;

    public BackupConfigExtrasController(BackupConfigExtrasService service) {
        this.service = service;
    }

    @PostMapping("/backups/run")
    @RequirePermission(area = Area.USERS_SETTINGS, action = Action.UPDATE)
    @Operation(summary = "Start a manual pg_dump backup now (insert a RUNNING row, run the dump, update the row)", description = "Not built yet: returns 501 NOT_IMPLEMENTED until FR-58 is done.")
    public JsonNode runBackup(@RequestBody(required = false) JsonNode body) {
        return service.runBackup(body);
    }

    @PostMapping("/backups/{id}/restore-check")
    @RequirePermission(area = Area.USERS_SETTINGS, action = Action.UPDATE)
    @Operation(summary = "Restore the backup into a scratch database and report whether it is usable", description = "Not built yet: returns 501 NOT_IMPLEMENTED until FR-58 is done.")
    public JsonNode restoreCheck(@PathVariable Long id, @RequestBody(required = false) JsonNode body) {
        return service.restoreCheck(id, body);
    }
}
