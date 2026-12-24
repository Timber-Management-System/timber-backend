package lk.timbertrack.sawmill.fr24_log_receiving.repository;

import jakarta.persistence.LockModeType;
import java.util.Optional;
import lk.timbertrack.core.persistence.BaseRepository;
import lk.timbertrack.sawmill.fr24_log_receiving.domain.LogReceipt;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Data access for sawmill.log_receipts. */
public interface LogReceiptRepository extends BaseRepository<LogReceipt> {

    boolean existsByTripId(Long tripId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from LogReceipt r where r.id = :id")
    Optional<LogReceipt> findForUpdate(@Param("id") Long id);
}
