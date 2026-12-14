package lk.timbertrack.sales.fr36_quotations_orders.api.dto;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import java.math.BigDecimal;
import java.time.LocalDate;
import lk.timbertrack.core.web.OnCreate;
import lk.timbertrack.core.web.OnUpdate;

/**
 * Body for create (POST) and update (PUT) of sales.quotations.
 * PUT changes only the fields that are not null, and needs the current {@code version} (409 VERSION_CONFLICT if stale).
 * Server-filled fields (status, approvals, totals, quote_no, audit columns) are not accepted here.
 */
public record QuotationRequest(
        @NotNull(groups = OnCreate.class) Long customerId,
        LocalDate quoteDate,
        LocalDate validUntil,
        @Digits(integer = 3, fraction = 2) @PositiveOrZero BigDecimal discountPct,
        @Digits(integer = 12, fraction = 2) @PositiveOrZero BigDecimal totalLkr,
        @NotNull(groups = OnUpdate.class) Long version) {
}
