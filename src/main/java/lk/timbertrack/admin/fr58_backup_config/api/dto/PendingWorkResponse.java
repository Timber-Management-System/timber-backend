package lk.timbertrack.admin.fr58_backup_config.api.dto;

import java.util.List;

/** For the backup container: backups to run now (MANUAL, SAFETY) and restores to perform, oldest first. */
public record PendingWorkResponse(List<Item> backups, List<Item> restores) {

    public record Item(Long id, String code, String type, String fileName) {
    }
}
