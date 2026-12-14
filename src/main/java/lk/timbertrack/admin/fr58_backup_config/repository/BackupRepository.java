package lk.timbertrack.admin.fr58_backup_config.repository;

import lk.timbertrack.admin.fr58_backup_config.domain.Backup;
import lk.timbertrack.core.persistence.BaseRepository;

/** Data access for admin.backups. Paging, sorting and filters come from {@link BaseRepository}. */
public interface BackupRepository extends BaseRepository<Backup> {

}
