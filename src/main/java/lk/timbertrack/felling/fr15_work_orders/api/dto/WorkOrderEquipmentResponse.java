package lk.timbertrack.felling.fr15_work_orders.api.dto;

import java.time.Instant;

/** What the API returns for one felling.work_order_equipment row. Secret columns are never included. */
public record WorkOrderEquipmentResponse(
        Long id,
        Long workOrderId,
        String equipment,
        Integer quantity,
        Long version,
        Instant createdAt,
        Long createdBy,
        Instant updatedAt,
        Long updatedBy) {
}
