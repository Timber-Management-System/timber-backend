package lk.timbertrack.inventory.fr30_stock_by_location.api.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/** One stock item with its names, as the inventory pages show it. */
public record StockLineView(long id, String code, String itemType, String species, String grade, String size,
        BigDecimal lengthM, Long locationId, String location, String locationType, BigDecimal onHandM3,
        BigDecimal reservedM3, int onHandQty, int reservedQty, BigDecimal minThresholdM3, BigDecimal unitCost,
        String batchNo, String logCode, Instant createdAt, Instant updatedAt, List<Reservation> reservations) {

    public record Reservation(long id, String referenceType, String reference, BigDecimal quantityM3) {
    }
}
