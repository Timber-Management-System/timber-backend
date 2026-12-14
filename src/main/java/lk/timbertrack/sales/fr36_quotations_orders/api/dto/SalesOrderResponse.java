package lk.timbertrack.sales.fr36_quotations_orders.api.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

/** What the API returns for one sales.sales_orders row. Secret columns are never included. */
public record SalesOrderResponse(
        Long id,
        String orderNo,
        Long customerId,
        Long quotationId,
        LocalDate orderDate,
        LocalDate expectedDate,
        BigDecimal amountLkr,
        String status,
        String cancelReason,
        Long version,
        Instant createdAt,
        Long createdBy,
        Instant updatedAt,
        Long updatedBy) {
}
