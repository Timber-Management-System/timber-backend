package lk.timbertrack.felling.fr17_log_tags.repository;

import lk.timbertrack.core.persistence.BaseRepository;
import lk.timbertrack.felling.fr17_log_tags.domain.TimberLog;

/** Data access for felling.logs. Paging, sorting and filters come from {@link BaseRepository}. */
public interface TimberLogRepository extends BaseRepository<TimberLog> {

}
