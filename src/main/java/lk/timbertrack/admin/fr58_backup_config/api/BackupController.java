package lk.timbertrack.admin.fr58_backup_config.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lk.timbertrack.admin.fr58_backup_config.api.dto.BackupRecordView;
import lk.timbertrack.admin.fr58_backup_config.api.dto.BackupScheduleView;
import lk.timbertrack.admin.fr58_backup_config.api.dto.BackupSummaryView;
import lk.timbertrack.admin.fr58_backup_config.api.dto.RestoreRequest;
import lk.timbertrack.admin.fr58_backup_config.service.BackupService;
import lk.timbertrack.core.security.Action;
import lk.timbertrack.core.security.Area;
import lk.timbertrack.core.security.RequirePermission;
import lk.timbertrack.core.web.ApiPaths;
import lk.timbertrack.core.web.PageQuery;
import lk.timbertrack.core.web.PageResponse;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** FR-58 backups (screen S-23): register, summary, run now, restore, download and the schedule (SDD 10.3). */
@RestController
@RequestMapping(ApiPaths.V1 + "/backups")
@Tag(name = "FR-58 Backup and system configuration")
public class BackupController {

    private final BackupService backups;

    public BackupController(BackupService backups) {
        this.backups = backups;
    }

    @GetMapping
    @RequirePermission(area = Area.USERS_SETTINGS, action = Action.READ)
    @Operation(summary = "Backups, newest first", description = "Filter type = AUTO, MANUAL or SAFETY. 1-based paging.")
    public PageResponse<BackupRecordView> list(@RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer pageSize, @RequestParam(required = false) String type) {
        return backups.list(new PageQuery(page, pageSize, null, null), type);
    }

    @GetMapping("/summary")
    @RequirePermission(area = Area.USERS_SETTINGS, action = Action.READ)
    @Operation(summary = "Last backup, next run, retention and storage used (FR-58.1)")
    public BackupSummaryView summary() {
        return backups.summary();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.ACCEPTED)
    @RequirePermission(area = Area.USERS_SETTINGS, action = Action.UPDATE)
    @Operation(summary = "Run a backup now", description = "The backup container picks the request up. 409 OPERATION_IN_PROGRESS "
            + "while a backup or restore is running (FR-58.2).")
    public BackupRecordView runNow() {
        return backups.requestBackup();
    }

    @GetMapping("/schedule")
    @RequirePermission(area = Area.USERS_SETTINGS, action = Action.READ)
    @Operation(summary = "The nightly backup schedule")
    public BackupScheduleView schedule() {
        return backups.schedule();
    }

    @PutMapping("/schedule")
    @RequirePermission(area = Area.USERS_SETTINGS, action = Action.UPDATE)
    @Operation(summary = "Save the nightly backup schedule (FR-58.5)")
    public BackupScheduleView saveSchedule(@Validated @RequestBody BackupScheduleView body) {
        return backups.saveSchedule(body);
    }

    @GetMapping("/{id}")
    @RequirePermission(area = Area.USERS_SETTINGS, action = Action.READ)
    @Operation(summary = "One backup")
    public BackupRecordView get(@PathVariable Long id) {
        return backups.get(id);
    }

    @PostMapping("/{id}/restore")
    @ResponseStatus(HttpStatus.ACCEPTED)
    @RequirePermission(area = Area.USERS_SETTINGS, action = Action.APPROVE)
    @Operation(summary = "Restore a backup", description = "Password again and the word RESTORE. A SAFETY backup runs first "
            + "(FR-58.3). Errors: INVALID_PASSWORD, INVALID_CONFIRMATION, BACKUP_NOT_RESTORABLE, OPERATION_IN_PROGRESS.")
    public BackupRecordView restore(@PathVariable Long id, @Validated @RequestBody RestoreRequest body) {
        return backups.requestRestore(id, body);
    }

    @GetMapping("/{id}/download")
    @RequirePermission(area = Area.USERS_SETTINGS, action = Action.APPROVE)
    @Operation(summary = "Download the backup file (administrators; audited, FR-58.4)")
    public ResponseEntity<Resource> download(@PathVariable Long id) {
        Resource file = backups.download(id);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(file.getFilename()).build().toString())
                .header("X-Content-Type-Options", "nosniff")
                .body(file);
    }
}
