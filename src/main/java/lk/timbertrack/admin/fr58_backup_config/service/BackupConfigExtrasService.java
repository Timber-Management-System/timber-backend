package lk.timbertrack.admin.fr58_backup_config.service;

import com.fasterxml.jackson.databind.JsonNode;
import lk.timbertrack.core.error.NotImplementedYetException;
import org.springframework.stereotype.Service;

/**
 * FR-58 Backup and system configuration: endpoints that are not plain create / read / update.
 * Each method is a TODO for the FR-58 developer. Read README.md in this folder first.
 */
@Service
public class BackupConfigExtrasService {

    /**
     * POST /backups/run
     * Start a manual pg_dump backup now (insert a RUNNING row, run the dump, update the row).
     * TODO(FR-58): replace JsonNode with a DTO record in api/dto, build the query, and remove the exception.
     */
    public JsonNode runBackup(JsonNode body) {
        throw new NotImplementedYetException("FR-58", "POST /backups/run");
    }

    /**
     * POST /backups/{id}/restore-check
     * Restore the backup into a scratch database and report whether it is usable.
     * TODO(FR-58): replace JsonNode with a DTO record in api/dto, build the query, and remove the exception.
     */
    public JsonNode restoreCheck(Long id, JsonNode body) {
        throw new NotImplementedYetException("FR-58", "POST /backups/{id}/restore-check");
    }
}
