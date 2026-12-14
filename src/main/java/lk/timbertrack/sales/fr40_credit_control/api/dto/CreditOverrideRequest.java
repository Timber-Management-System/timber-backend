package lk.timbertrack.sales.fr40_credit_control.api.dto;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import lk.timbertrack.core.web.OnCreate;
import lk.timbertrack.core.web.OnUpdate;

/**
 * Body for create (POST) and update (PUT) of sales.credit_overrides.
 * PUT changes only the fields that are not null, and needs the current {@code version} (409 VERSION_CONFLICT if stale).
 * Server-filled fields (status, approvals, totals, audit columns) are not accepted here.
 */
public record CreditOverrideRequest(
        @NotNull(groups = OnCreate.class) Long customerId,
        Long orderId,
        @Digits(integer = 12, fraction = 2) @PositiveOrZero BigDecimal amountLkr,
        @Size(max = 4000) String reason,
        @NotNull(groups = OnUpdate.class) Long version) {
}
