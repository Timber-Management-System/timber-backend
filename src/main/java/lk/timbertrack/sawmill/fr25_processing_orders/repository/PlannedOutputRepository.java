package lk.timbertrack.sawmill.fr25_processing_orders.repository;

import java.util.List;
import lk.timbertrack.core.persistence.BaseRepository;
import lk.timbertrack.sawmill.fr25_processing_orders.domain.PlannedOutput;

/** Data access for sawmill.planned_outputs. Paging, sorting and filters come from {@link BaseRepository}. */
public interface PlannedOutputRepository extends BaseRepository<PlannedOutput> {
    /** Rows of one parent, oldest first. */
    List<PlannedOutput> findByOrderIdAndVoidedFalseOrderByIdAsc(Long orderId);
}
