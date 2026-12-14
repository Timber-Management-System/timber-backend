package lk.timbertrack.sales.fr39_invoicing_payments.api.dto;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import lk.timbertrack.core.web.OnCreate;
import lk.timbertrack.core.web.OnUpdate;

/**
 * Body for create (POST) and update (PUT) of sales.payments.
 * PUT changes only the fields that are not null, and needs the current {@code version} (409 VERSION_CONFLICT if stale).
 * Server-filled fields (status, approvals, totals, receipt_no, audit columns) are not accepted here.
 */
public record PaymentRequest(
        @NotNull(groups = OnCreate.class) Long customerId,
        LocalDate paidOn,
        @Digits(integer = 12, fraction = 2) @PositiveOrZero BigDecimal amount,
        @Size(max = 64) String method,
        @Size(max = 255) String reference,
        @NotNull(groups = OnUpdate.class) Long version) {
}
