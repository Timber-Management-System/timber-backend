package lk.timbertrack.sawmill.fr25_processing_orders.api.dto;

import java.math.BigDecimal;
import java.time.Instant;

/** What the API returns for one sawmill.planned_outputs row. Secret columns are never included. */
public record PlannedOutputResponse(
        Long id,
        Long orderId,
        String product,
        String size,
        BigDecimal lengthM,
        String grade,
        BigDecimal widthMm,
        BigDecimal thicknessMm,
        Integer quantity,
        BigDecimal volumeM3,
        boolean voided,
        Long version,
        Instant createdAt,
        Long createdBy,
        Instant updatedAt,
        Long updatedBy) {
}
