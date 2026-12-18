package lk.timbertrack.reporting.fr52_inventory_ageing.api.dto;

import java.math.BigDecimal;

/** Totals for one age bucket: number of stock items and total stock volume in m3. */
public record InventoryAgeingSummary(String bucket, long items, BigDecimal volumeM3) {
}
