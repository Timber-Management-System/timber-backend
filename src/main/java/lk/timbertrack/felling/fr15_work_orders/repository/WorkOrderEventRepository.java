package lk.timbertrack.felling.fr15_work_orders.repository;

import java.util.List;
import lk.timbertrack.core.persistence.BaseRepository;
import lk.timbertrack.felling.fr15_work_orders.domain.WorkOrderEvent;

/** Data access for felling.work_order_events. Paging, sorting and filters come from {@link BaseRepository}. */
public interface WorkOrderEventRepository extends BaseRepository<WorkOrderEvent> {
    /** Rows of one parent, oldest first. */
    List<WorkOrderEvent> findByWorkOrderIdOrderByIdAsc(Long workOrderId);
}
