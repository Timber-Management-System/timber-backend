package lk.timbertrack.sawmill.fr25_processing_orders.repository;

import java.util.List;
import lk.timbertrack.core.persistence.BaseRepository;
import lk.timbertrack.sawmill.fr25_processing_orders.domain.ProcessingInput;

/** Data access for sawmill.processing_inputs. Paging, sorting and filters come from {@link BaseRepository}. */
public interface ProcessingInputRepository extends BaseRepository<ProcessingInput> {
    /** Rows of one parent, oldest first. */
    List<ProcessingInput> findByOrderIdAndVoidedFalseOrderByIdAsc(Long orderId);

    boolean existsByOrderIdAndLogIdAndVoidedFalse(Long orderId, Long logId);

    boolean existsByLogIdAndAllocatedTrueAndVoidedFalse(Long logId);
}
