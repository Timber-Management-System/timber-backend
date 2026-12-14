package lk.timbertrack.sales.fr39_invoicing_payments.api.dto;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.PositiveOrZero;
import java.math.BigDecimal;
import lk.timbertrack.core.web.OnCreate;

/**
 * Body for adding one sales.payment_allocations row under its parent. The parent id comes from the URL.
 */
public record PaymentAllocationRequest(
        Long invoiceId,
        @Digits(integer = 12, fraction = 2) @PositiveOrZero BigDecimal amount) {
}
