package lk.timbertrack.felling.fr15_work_orders.service;

import lk.timbertrack.felling.fr15_work_orders.api.dto.WorkOrderRequest;
import lk.timbertrack.felling.fr15_work_orders.api.dto.WorkOrderResponse;
import lk.timbertrack.felling.fr15_work_orders.domain.WorkOrder;

/** Plain Java mapping between WorkOrder and its DTOs. Add a field here when you add a column. */
public final class WorkOrderMapper {

    private WorkOrderMapper() {
    }

    public static WorkOrderResponse toResponse(WorkOrder e) {
        return new WorkOrderResponse(
                e.getId(),
                e.getWoNo(),
                e.getPermitId(),
                e.getSiteId(),
                e.getTeamId(),
                e.getPlannedStart(),
                e.getPlannedEnd(),
                e.getStatus(),
                e.getInstructions(),
                e.getIssuedBy(),
                e.getVersion(),
                e.getCreatedAt(),
                e.getCreatedBy(),
                e.getUpdatedAt(),
                e.getUpdatedBy());
    }

    /** Copies the non-null request fields onto the entity (create and partial update). */
    public static void apply(WorkOrderRequest r, WorkOrder e) {
        if (r.permitId() != null) {
            e.setPermitId(r.permitId());
        }
        if (r.siteId() != null) {
            e.setSiteId(r.siteId());
        }
        if (r.teamId() != null) {
            e.setTeamId(r.teamId());
        }
        if (r.plannedStart() != null) {
            e.setPlannedStart(r.plannedStart());
        }
        if (r.plannedEnd() != null) {
            e.setPlannedEnd(r.plannedEnd());
        }
        if (r.instructions() != null) {
            e.setInstructions(r.instructions());
        }
    }
}
