package lk.timbertrack.felling.fr15_work_orders.repository;

import lk.timbertrack.core.persistence.BaseRepository;
import lk.timbertrack.felling.fr15_work_orders.domain.WorkOrder;

/** Data access for felling.work_orders. Paging, sorting and filters come from {@link BaseRepository}. */
public interface WorkOrderRepository extends BaseRepository<WorkOrder> {

}
