package lk.timbertrack.felling.fr15_work_orders.repository;

import java.util.List;
import lk.timbertrack.core.persistence.BaseRepository;
import lk.timbertrack.felling.fr15_work_orders.domain.WorkOrderTree;

/** Data access for felling.work_order_trees. Paging, sorting and filters come from {@link BaseRepository}. */
public interface WorkOrderTreeRepository extends BaseRepository<WorkOrderTree> {
    /** Rows of one parent, oldest first. */
    List<WorkOrderTree> findByWorkOrderIdOrderByIdAsc(Long workOrderId);
}
