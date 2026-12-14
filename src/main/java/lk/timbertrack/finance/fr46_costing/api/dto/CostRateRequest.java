package lk.timbertrack.finance.fr46_costing.api.dto;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import lk.timbertrack.core.web.OnCreate;
import lk.timbertrack.core.web.OnUpdate;

/**
 * Body for create (POST) and update (PUT) of finance.cost_rates.
 * PUT changes only the fields that are not null, and needs the current {@code version} (409 VERSION_CONFLICT if stale).
 * Server-filled fields (status, approvals, totals, audit columns) are not accepted here.
 */
public record CostRateRequest(
        @NotBlank(groups = OnCreate.class) @Size(max = 64) String rateType,
        @Digits(integer = 10, fraction = 4) @PositiveOrZero BigDecimal value,
        @NotNull(groups = OnCreate.class) LocalDate effectiveFrom,
        @NotNull(groups = OnUpdate.class) Long version) {
}
