package lk.timbertrack.felling.fr15_work_orders.service;

import lk.timbertrack.felling.fr15_work_orders.api.dto.WorkOrderEventRequest;
import lk.timbertrack.felling.fr15_work_orders.api.dto.WorkOrderEventResponse;
import lk.timbertrack.felling.fr15_work_orders.domain.WorkOrderEvent;

/** Plain Java mapping between WorkOrderEvent and its DTOs. Add a field here when you add a column. */
public final class WorkOrderEventMapper {

    private WorkOrderEventMapper() {
    }

    public static WorkOrderEventResponse toResponse(WorkOrderEvent e) {
        return new WorkOrderEventResponse(
                e.getId(),
                e.getWorkOrderId(),
                e.getEvent(),
                e.getNote(),
                e.getByUser(),
                e.getAt(),
                e.getVersion(),
                e.getCreatedAt(),
                e.getCreatedBy(),
                e.getUpdatedAt(),
                e.getUpdatedBy());
    }

    /** Copies the non-null request fields onto the entity (create and partial update). */
    public static void apply(WorkOrderEventRequest r, WorkOrderEvent e) {
        if (r.event() != null) {
            e.setEvent(r.event());
        }
        if (r.note() != null) {
            e.setNote(r.note());
        }
    }
}
