package lk.timbertrack.inventory.fr34_stock_valuation.api.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Today's stored valuation. Items without a unit cost count as zero value and are reported. */
public record SnapshotView(LocalDate snapshotDate, long items, long itemsWithoutCost, BigDecimal totalValueLkr) {
}
