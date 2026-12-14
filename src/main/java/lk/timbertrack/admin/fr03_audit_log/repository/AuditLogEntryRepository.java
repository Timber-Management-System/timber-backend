package lk.timbertrack.admin.fr03_audit_log.repository;

import lk.timbertrack.admin.fr03_audit_log.domain.AuditLogEntry;
import lk.timbertrack.core.persistence.BaseRepository;

/** Data access for admin.audit_log. Paging, sorting and filters come from {@link BaseRepository}. */
public interface AuditLogEntryRepository extends BaseRepository<AuditLogEntry> {

}
