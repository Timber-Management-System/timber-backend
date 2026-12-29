package lk.timbertrack.inventory.fr31_stock_movements.api.dto;

import java.math.BigDecimal;
import java.time.Instant;

/** One line of the movements page. {@code adjustmentId} is set while an adjustment or scrap is not approved. */
public record LedgerEntryView(String key, String number, long itemId, String itemCode, String type, String fromLocation,
        String toLocation, BigDecimal quantityM3, Integer direction, String user, Instant at, String reason,
        String reference, String status, Long adjustmentId, Long version) {
}
