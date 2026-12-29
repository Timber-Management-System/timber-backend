package lk.timbertrack.reporting.fr52_inventory_ageing.api.dto;

import java.math.BigDecimal;

/** One stock item in the FR-52 inventory ageing report. */
public record InventoryAgeingRow(
        long id,
        String itemCode,
        String itemType,
        String species,
        String grade,
        String size,
        String batchNo,
        Long locationId,
        String locationCode,
        String locationName,
        BigDecimal onHandM3,
        BigDecimal reservedM3,
        String status,
        int ageDays,
        String bucket) {
}
