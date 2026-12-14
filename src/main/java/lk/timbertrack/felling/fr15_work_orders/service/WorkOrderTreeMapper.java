package lk.timbertrack.felling.fr15_work_orders.service;

import lk.timbertrack.felling.fr15_work_orders.api.dto.WorkOrderTreeRequest;
import lk.timbertrack.felling.fr15_work_orders.api.dto.WorkOrderTreeResponse;
import lk.timbertrack.felling.fr15_work_orders.domain.WorkOrderTree;

/** Plain Java mapping between WorkOrderTree and its DTOs. Add a field here when you add a column. */
public final class WorkOrderTreeMapper {

    private WorkOrderTreeMapper() {
    }

    public static WorkOrderTreeResponse toResponse(WorkOrderTree e) {
        return new WorkOrderTreeResponse(
                e.getId(),
                e.getWorkOrderId(),
                e.getTreeId(),
                e.getStatus(),
                e.getVersion(),
                e.getCreatedAt(),
                e.getCreatedBy(),
                e.getUpdatedAt(),
                e.getUpdatedBy());
    }

    /** Copies the non-null request fields onto the entity (create and partial update). */
    public static void apply(WorkOrderTreeRequest r, WorkOrderTree e) {
        if (r.treeId() != null) {
            e.setTreeId(r.treeId());
        }
    }
}
