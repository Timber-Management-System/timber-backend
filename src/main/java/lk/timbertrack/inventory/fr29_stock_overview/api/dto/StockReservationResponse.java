package lk.timbertrack.inventory.fr29_stock_overview.api.dto;

import java.math.BigDecimal;
import java.time.Instant;

/** What the API returns for one inventory.stock_reservations row. Secret columns are never included. */
public record StockReservationResponse(
        Long id,
        Long itemId,
        String referenceType,
        Long referenceId,
        BigDecimal reservedM3,
        String status,
        Instant expiresAt,
        Long version,
        Instant createdAt,
        Long createdBy,
        Instant updatedAt,
        Long updatedBy) {
}
