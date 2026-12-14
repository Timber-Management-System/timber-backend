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
 * Body for create (POST) and update (PUT) of sales.invoices.
 * PUT changes only the fields that are not null, and needs the current {@code version} (409 VERSION_CONFLICT if stale).
 * Server-filled fields (status, approvals, totals, invoice_no, audit columns) are not accepted here.
 */
public record InvoiceRequest(
        @NotNull(groups = OnCreate.class) Long customerId,
        Long orderId,
        Long dispatchId,
        LocalDate issueDate,
        LocalDate dueDate,
        @Digits(integer = 12, fraction = 2) @PositiveOrZero BigDecimal subtotal,
        @Digits(integer = 12, fraction = 2) @PositiveOrZero BigDecimal taxTotal,
        @Digits(integer = 12, fraction = 2) @PositiveOrZero BigDecimal total,
        @Size(max = 4000) String voidReason,
        @NotNull(groups = OnUpdate.class) Long version) {
}
