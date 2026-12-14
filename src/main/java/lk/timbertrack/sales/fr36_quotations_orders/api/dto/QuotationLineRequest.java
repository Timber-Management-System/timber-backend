package lk.timbertrack.sales.fr36_quotations_orders.api.dto;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import lk.timbertrack.core.web.OnCreate;

/**
 * Body for adding one sales.quotation_lines row under its parent. The parent id comes from the URL.
 */
public record QuotationLineRequest(
        Long priceListId,
        Long speciesId,
        @Size(max = 64) String grade,
        @Size(max = 64) String size,
        @Digits(integer = 9, fraction = 3) @PositiveOrZero BigDecimal quantityM3,
        @Digits(integer = 12, fraction = 2) @PositiveOrZero BigDecimal unitPrice,
        @Digits(integer = 12, fraction = 2) @PositiveOrZero BigDecimal lineTotal) {
}
