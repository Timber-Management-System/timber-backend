package lk.timbertrack.sawmill.fr25_processing_orders.api.dto;

import java.math.BigDecimal;
import java.time.Instant;

/** What the API returns for one sawmill.processing_inputs row. Secret columns are never included. */
public record ProcessingInputResponse(
        Long id,
        Long orderId,
        Long logId,
        BigDecimal volumeM3,
        Instant issuedAt,
        boolean voided,
        boolean allocated,
        Long version,
        Instant createdAt,
        Long createdBy,
        Instant updatedAt,
        Long updatedBy) {
}
