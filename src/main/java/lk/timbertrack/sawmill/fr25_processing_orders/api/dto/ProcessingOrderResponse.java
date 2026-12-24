package lk.timbertrack.sawmill.fr25_processing_orders.api.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

/** What the API returns for one sawmill.processing_orders row. Secret columns are never included. */
public record ProcessingOrderResponse(
        Long id,
        String orderNo,
        Long machineId,
        Long speciesId,
        Long salesOrderId,
        LocalDate plannedDate,
        BigDecimal targetOutputM3,
        String status,
        Long supervisorId,
        Long locationId,
        Long operatorId,
        Short draftStep,
        String cancelReason,
        Long version,
        Instant createdAt,
        Long createdBy,
        Instant updatedAt,
        Long updatedBy) {
}
