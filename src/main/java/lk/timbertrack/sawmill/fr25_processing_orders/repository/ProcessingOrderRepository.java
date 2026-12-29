package lk.timbertrack.sawmill.fr25_processing_orders.repository;

import java.util.Optional;
import jakarta.persistence.LockModeType;
import lk.timbertrack.core.persistence.BaseRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import lk.timbertrack.sawmill.fr25_processing_orders.domain.ProcessingOrder;

/** Data access for sawmill.processing_orders. Paging, sorting and filters come from {@link BaseRepository}. */
public interface ProcessingOrderRepository extends BaseRepository<ProcessingOrder> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select o from ProcessingOrder o where o.id = :id")
    Optional<ProcessingOrder> findLockedById(@Param("id") Long id);
}
