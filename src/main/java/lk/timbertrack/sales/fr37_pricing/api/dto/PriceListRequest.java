package lk.timbertrack.sales.fr37_pricing.api.dto;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import lk.timbertrack.core.web.OnCreate;
import lk.timbertrack.core.web.OnUpdate;

/**
 * Body for create (POST) and update (PUT) of sales.price_lists.
 * PUT changes only the fields that are not null, and needs the current {@code version} (409 VERSION_CONFLICT if stale).
 * Server-filled fields (status, approvals, totals, audit columns) are not accepted here.
 */
public record PriceListRequest(
        Long speciesId,
        @Size(max = 64) String grade,
        @Size(max = 64) String size,
        @Digits(integer = 12, fraction = 2) @PositiveOrZero BigDecimal pricePerM3,
        @Digits(integer = 3, fraction = 2) @PositiveOrZero BigDecimal maxDiscountPct,
        LocalDate effectiveFrom,
        @NotNull(groups = OnUpdate.class) Long version) {
}
