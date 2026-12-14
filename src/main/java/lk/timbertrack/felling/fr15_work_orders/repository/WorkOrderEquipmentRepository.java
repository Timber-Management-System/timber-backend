package lk.timbertrack.felling.fr15_work_orders.repository;

import java.util.List;
import lk.timbertrack.core.persistence.BaseRepository;
import lk.timbertrack.felling.fr15_work_orders.domain.WorkOrderEquipment;

/** Data access for felling.work_order_equipment. Paging, sorting and filters come from {@link BaseRepository}. */
public interface WorkOrderEquipmentRepository extends BaseRepository<WorkOrderEquipment> {
    /** Rows of one parent, oldest first. */
    List<WorkOrderEquipment> findByWorkOrderIdOrderByIdAsc(Long workOrderId);
}
