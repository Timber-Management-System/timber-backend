package lk.timbertrack.sales.fr38_dispatch.api.dto;

import java.time.Instant;
import java.time.LocalDate;

/** What the API returns for one sales.dispatches row. Secret columns are never included. */
public record DispatchResponse(
        Long id,
        String dispatchNo,
        Long orderId,
        LocalDate dispatchDate,
        Long vehicleId,
        String driverName,
        String status,
        String receivedBy,
        Instant deliveredAt,
        Long version,
        Instant createdAt,
        Long createdBy,
        Instant updatedAt,
        Long updatedBy) {
}
