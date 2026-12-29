package lk.timbertrack.inventory.fr30_stock_by_location.api.dto;

import java.math.BigDecimal;

/** Stock of one location. The "total" figures include its child locations. Value is unit cost x m3 on hand. */
public record LocationStockView(Long id, String code, String name, String type, Long parentId, long items, BigDecimal onHandM3,
        BigDecimal valueLkr, long totalItems, BigDecimal totalOnHandM3, BigDecimal totalValueLkr) {
}
