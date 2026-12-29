package lk.timbertrack.licence.fr08_transport_permit.repository;

import jakarta.persistence.LockModeType;
import java.util.Optional;
import lk.timbertrack.core.persistence.BaseRepository;
import lk.timbertrack.licence.fr08_transport_permit.domain.TransportPermit;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Data access for licence.transport_permits. Paging, sorting and filters come from {@link BaseRepository}. */
public interface TransportPermitRepository extends BaseRepository<TransportPermit> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from TransportPermit t where t.id = :id")
    Optional<TransportPermit> lockById(@Param("id") Long id);
}
