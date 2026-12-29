package lk.timbertrack.finance.fr46_costing.api.dto;

import java.math.BigDecimal;
import java.util.Map;

/**
 * Cost of one processing order: the input logs (stock unit cost x m3) plus its cost entries by category (labour,
 * machine, transport, overhead...). costPerM3 is over the posted output, and left out while there is none.
 */
public record BatchCostView(Long orderId, String orderNo, String status, BigDecimal inputM3, BigDecimal outputM3,
        BigDecimal logCostLkr, Map<String, BigDecimal> entriesLkr, BigDecimal totalLkr, BigDecimal costPerM3) {
}
