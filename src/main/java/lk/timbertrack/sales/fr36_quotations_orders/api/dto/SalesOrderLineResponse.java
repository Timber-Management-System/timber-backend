package lk.timbertrack.sales.fr36_quotations_orders.api.dto;

import java.math.BigDecimal;
import java.time.Instant;

/** What the API returns for one sales.sales_order_lines row. Secret columns are never included. */
public record SalesOrderLineResponse(
        Long id,
        Long orderId,
        Long speciesId,
        String grade,
        String size,
        BigDecimal quantityM3,
        BigDecimal unitPrice,
        BigDecimal dispatchedM3,
        Long reservationId,
        Long version,
        Instant createdAt,
        Long createdBy,
        Instant updatedAt,
        Long updatedBy) {
}
