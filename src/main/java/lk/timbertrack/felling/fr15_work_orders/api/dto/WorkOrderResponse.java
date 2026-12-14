package lk.timbertrack.felling.fr15_work_orders.api.dto;

import java.time.Instant;
import java.time.LocalDate;

/** What the API returns for one felling.work_orders row. Secret columns are never included. */
public record WorkOrderResponse(
        Long id,
        String woNo,
        Long permitId,
        Long siteId,
        Long teamId,
        LocalDate plannedStart,
        LocalDate plannedEnd,
        String status,
        String instructions,
        Long issuedBy,
        Long version,
        Instant createdAt,
        Long createdBy,
        Instant updatedAt,
        Long updatedBy) {
}
