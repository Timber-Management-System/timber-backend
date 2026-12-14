package lk.timbertrack.finance.fr49_profitability.api.dto;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import java.math.BigDecimal;
import java.time.LocalDate;
import lk.timbertrack.core.web.OnCreate;
import lk.timbertrack.core.web.OnUpdate;

/**
 * Body for create (POST) and update (PUT) of finance.margin_settings.
 * PUT changes only the fields that are not null, and needs the current {@code version} (409 VERSION_CONFLICT if stale).
 * Server-filled fields (status, approvals, totals, audit columns) are not accepted here.
 */
public record MarginSettingRequest(
        @Digits(integer = 3, fraction = 2) @PositiveOrZero BigDecimal targetMarginPct,
        @Digits(integer = 3, fraction = 2) @PositiveOrZero BigDecimal warningMarginPct,
        LocalDate effectiveFrom,
        @NotNull(groups = OnUpdate.class) Long version) {
}
