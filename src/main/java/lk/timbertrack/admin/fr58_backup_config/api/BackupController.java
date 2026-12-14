package lk.timbertrack.admin.fr58_backup_config.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.Map;
import lk.timbertrack.admin.fr58_backup_config.api.dto.BackupResponse;
import lk.timbertrack.admin.fr58_backup_config.service.BackupService;
import lk.timbertrack.core.security.Action;
import lk.timbertrack.core.security.Area;
import lk.timbertrack.core.security.RequirePermission;
import lk.timbertrack.core.web.ApiPaths;
import lk.timbertrack.core.web.PageQuery;
import lk.timbertrack.core.web.PageResponse;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * FR-58 Backup and system configuration: REST endpoints for admin.backups.
 * Controllers only translate HTTP to service calls. No business logic and no repositories here.
 * There is no DELETE endpoint on purpose (BR-09): records are cancelled, voided or adjusted instead.
 */
@RestController
@RequestMapping(ApiPaths.V1 + "/backups")
@Tag(name = "FR-58 Backup and system configuration")
public class BackupController {

    private final BackupService service;

    public BackupController(BackupService service) {
        this.service = service;
    }

    @GetMapping
    @RequirePermission(area = Area.USERS_SETTINGS, action = Action.READ)
    @Operation(summary = "List backups", description = "1-based paging: page, pageSize (max 100), sort=field,asc|desc, q=search text, and any filter field as a query parameter.")
    public PageResponse<BackupResponse> list(@ParameterObject PageQuery page, @RequestParam Map<String, String> params) {
        return service.list(page, params);
    }

    @GetMapping("/{id}")
    @RequirePermission(area = Area.USERS_SETTINGS, action = Action.READ)
    @Operation(summary = "Get one backup")
    public BackupResponse get(@PathVariable Long id) {
        return service.get(id);
    }
}
