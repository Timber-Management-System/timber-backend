package lk.timbertrack.sales.fr38_dispatch.api.dto;

import java.math.BigDecimal;
import java.time.Instant;

/** What the API returns for one sales.dispatch_lines row. Secret columns are never included. */
public record DispatchLineResponse(
        Long id,
        Long dispatchId,
        Long orderLineId,
        Long stockItemId,
        BigDecimal quantityM3,
        Long movementId,
        Long version,
        Instant createdAt,
        Long createdBy,
        Instant updatedAt,
        Long updatedBy) {
}
