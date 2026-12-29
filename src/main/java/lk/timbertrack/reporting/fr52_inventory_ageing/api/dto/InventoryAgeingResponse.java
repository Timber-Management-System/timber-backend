package lk.timbertrack.reporting.fr52_inventory_ageing.api.dto;

import java.util.List;

/** Body of GET /reports/inventory-ageing: one page of rows plus the bucket summary for all filtered rows. */
public record InventoryAgeingResponse(
        List<InventoryAgeingRow> items,
        int page,
        int pageSize,
        long totalItems,
        List<InventoryAgeingSummary> summary) {
}
