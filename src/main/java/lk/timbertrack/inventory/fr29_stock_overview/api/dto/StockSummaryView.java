package lk.timbertrack.inventory.fr29_stock_overview.api.dto;

import java.math.BigDecimal;
import java.util.List;

/** Stock totals for the overview cards: overall, and by species, grade and status. */
public record StockSummaryView(Total total, List<Group> bySpecies, List<Group> byGrade, List<Group> byStatus) {

    public record Total(long items, BigDecimal onHandM3, BigDecimal reservedM3, BigDecimal availableM3) {
    }

    public record Group(String key, long items, BigDecimal onHandM3, BigDecimal reservedM3) {
    }
}
