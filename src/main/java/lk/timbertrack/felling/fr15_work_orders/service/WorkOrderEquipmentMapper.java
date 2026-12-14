package lk.timbertrack.felling.fr15_work_orders.service;

import lk.timbertrack.felling.fr15_work_orders.api.dto.WorkOrderEquipmentRequest;
import lk.timbertrack.felling.fr15_work_orders.api.dto.WorkOrderEquipmentResponse;
import lk.timbertrack.felling.fr15_work_orders.domain.WorkOrderEquipment;

/** Plain Java mapping between WorkOrderEquipment and its DTOs. Add a field here when you add a column. */
public final class WorkOrderEquipmentMapper {

    private WorkOrderEquipmentMapper() {
    }

    public static WorkOrderEquipmentResponse toResponse(WorkOrderEquipment e) {
        return new WorkOrderEquipmentResponse(
                e.getId(),
                e.getWorkOrderId(),
                e.getEquipment(),
                e.getQuantity(),
                e.getVersion(),
                e.getCreatedAt(),
                e.getCreatedBy(),
                e.getUpdatedAt(),
                e.getUpdatedBy());
    }

    /** Copies the non-null request fields onto the entity (create and partial update). */
    public static void apply(WorkOrderEquipmentRequest r, WorkOrderEquipment e) {
        if (r.equipment() != null) {
            e.setEquipment(r.equipment());
        }
        if (r.quantity() != null) {
            e.setQuantity(r.quantity());
        }
    }
}
