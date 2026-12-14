package lk.timbertrack.felling.fr15_work_orders.api.dto;

import java.time.Instant;

/** What the API returns for one felling.work_order_trees row. Secret columns are never included. */
public record WorkOrderTreeResponse(
        Long id,
        Long workOrderId,
        Long treeId,
        String status,
        Long version,
        Instant createdAt,
        Long createdBy,
        Instant updatedAt,
        Long updatedBy) {
}
