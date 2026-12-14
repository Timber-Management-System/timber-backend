package lk.timbertrack.sales.fr39_invoicing_payments.api.dto;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import lk.timbertrack.core.web.OnCreate;

/**
 * Body for adding one sales.invoice_lines row under its parent. The parent id comes from the URL.
 */
public record InvoiceLineRequest(
        Long speciesId,
        @Size(max = 64) String grade,
        @Digits(integer = 9, fraction = 3) @PositiveOrZero BigDecimal quantityM3,
        @Digits(integer = 12, fraction = 2) @PositiveOrZero BigDecimal unitPrice,
        @Digits(integer = 3, fraction = 2) @PositiveOrZero BigDecimal taxRate,
        @Digits(integer = 12, fraction = 2) @PositiveOrZero BigDecimal lineTotal) {
}
