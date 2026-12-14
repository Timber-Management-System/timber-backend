package lk.timbertrack.inventory.fr31_stock_movements.api.dto;

import java.math.BigDecimal;
import java.time.Instant;

/** What the API returns for one inventory.stock_movements row. Secret columns are never included. */
public record StockMovementResponse(
        Long id,
        String movementNo,
        Long itemId,
        String type,
        Long fromLocationId,
        Long toLocationId,
        BigDecimal quantityM3,
        Short direction,
        String reason,
        String referenceType,
        Long referenceId,
        String status,
        Instant postedAt,
        Long postedBy,
        Long version,
        Instant createdAt,
        Long createdBy,
        Instant updatedAt,
        Long updatedBy) {
}
