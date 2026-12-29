package lk.timbertrack.inventory.fr32_stock_take_alerts.api.dto;

import java.time.LocalDate;

/** A stock take session for the session picker: OPEN and SUBMITTED are still active, APPROVED is completed. */
public record StockTakeSessionOption(
        String id,
        String sessionNo,
        LocalDate countDate,
        Long locationId,
        String locationName,
        String status,
        int lineCount) {
}
