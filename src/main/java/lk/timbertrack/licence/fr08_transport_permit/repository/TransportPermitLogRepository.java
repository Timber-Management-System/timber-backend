package lk.timbertrack.licence.fr08_transport_permit.repository;

import java.util.List;
import lk.timbertrack.core.persistence.BaseRepository;
import lk.timbertrack.licence.fr08_transport_permit.domain.TransportPermitLog;

/** Data access for licence.transport_permit_logs. Paging, sorting and filters come from {@link BaseRepository}. */
public interface TransportPermitLogRepository extends BaseRepository<TransportPermitLog> {
    /** Rows of one parent, oldest first. */
    List<TransportPermitLog> findByTransportPermitIdOrderByIdAsc(Long transportPermitId);

    /** Active logs linked to one transport permit, oldest first. */
    List<TransportPermitLog> findByTransportPermitIdAndActiveTrueOrderByIdAsc(Long transportPermitId);
}
