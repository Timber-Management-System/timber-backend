package lk.timbertrack.admin.fr58_backup_config.api;

import io.swagger.v3.oas.annotations.Hidden;
import lk.timbertrack.admin.fr58_backup_config.api.dto.BackupRecordView;
import lk.timbertrack.admin.fr58_backup_config.api.dto.BackupResultRequest;
import lk.timbertrack.admin.fr58_backup_config.api.dto.PendingWorkResponse;
import lk.timbertrack.admin.fr58_backup_config.api.dto.RestoreResultRequest;
import lk.timbertrack.admin.fr58_backup_config.service.BackupService;
import lk.timbertrack.core.error.ApiException;
import lk.timbertrack.core.error.PlatformErrorCode;
import lk.timbertrack.core.web.ApiPaths;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * For the backup container only (SDD 6.12), not for browsers: no session, a shared token in the X-Backup-Token
 * header (TT_BACKUP_TOKEN). With no token configured every call is refused. Caddy does not route /api/v1/internal
 * from the internet; the container calls the api service on the private Docker network.
 */
@Hidden
@RestController
@RequestMapping(ApiPaths.V1 + "/internal/backups")
public class InternalBackupController {

    private final BackupService backups;
    private final String token;

    public InternalBackupController(BackupService backups, @Value("${timbertrack.backup.token:}") String token) {
        this.backups = backups;
        this.token = token;
    }

    @GetMapping("/pending")
    public PendingWorkResponse pending(@RequestHeader(value = "X-Backup-Token", required = false) String given) {
        check(given);
        return backups.pending();
    }

    @PostMapping("/result")
    public BackupRecordView backupResult(@RequestHeader(value = "X-Backup-Token", required = false) String given,
            @Validated @RequestBody BackupResultRequest body) {
        check(given);
        return backups.recordBackupResult(body);
    }

    @PostMapping("/{id}/restore-result")
    public BackupRecordView restoreResult(@RequestHeader(value = "X-Backup-Token", required = false) String given,
            @PathVariable Long id, @Validated @RequestBody RestoreResultRequest body) {
        check(given);
        return backups.recordRestoreResult(id, body);
    }

    private void check(String given) {
        if (!BackupService.tokenMatches(token, given)) {
            throw new ApiException(PlatformErrorCode.FORBIDDEN, "Not allowed");
        }
    }
}
