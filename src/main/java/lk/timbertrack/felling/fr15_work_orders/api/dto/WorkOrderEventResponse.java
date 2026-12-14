package lk.timbertrack.felling.fr15_work_orders.api.dto;

import java.time.Instant;

/** What the API returns for one felling.work_order_events row. Secret columns are never included. */
public record WorkOrderEventResponse(
        Long id,
        Long workOrderId,
        String event,
        String note,
        Long byUser,
        Instant at,
        Long version,
        Instant createdAt,
        Long createdBy,
        Instant updatedAt,
        Long updatedBy) {
}
