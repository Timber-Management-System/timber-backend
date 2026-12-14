package lk.timbertrack.inventory.fr32_stock_take_alerts.api.dto;

import java.time.Instant;
import java.time.LocalDate;

/** What the API returns for one inventory.stock_take_sessions row. Secret columns are never included. */
public record StockTakeResponse(
        Long id,
        String sessionNo,
        Long locationId,
        LocalDate countDate,
        String status,
        Long startedBy,
        Long version,
        Instant createdAt,
        Long createdBy,
        Instant updatedAt,
        Long updatedBy) {
}
