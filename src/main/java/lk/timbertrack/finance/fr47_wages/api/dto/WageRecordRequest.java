package lk.timbertrack.finance.fr47_wages.api.dto;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import java.math.BigDecimal;
import java.time.LocalDate;
import lk.timbertrack.core.web.OnCreate;
import lk.timbertrack.core.web.OnUpdate;

/**
 * Body for create (POST) and update (PUT) of finance.wage_records.
 * PUT changes only the fields that are not null, and needs the current {@code version} (409 VERSION_CONFLICT if stale).
 * Server-filled fields (status, approvals, totals, audit columns) are not accepted here.
 */
public record WageRecordRequest(
        @NotNull(groups = OnCreate.class) Long workerId,
        @NotNull(groups = OnCreate.class) LocalDate weekStart,
        @Digits(integer = 3, fraction = 1) @PositiveOrZero BigDecimal daysWorked,
        @Digits(integer = 4, fraction = 2) @PositiveOrZero BigDecimal overtimeHours,
        @Digits(integer = 12, fraction = 2) @PositiveOrZero BigDecimal gross,
        @Digits(integer = 12, fraction = 2) @PositiveOrZero BigDecimal deductions,
        @Digits(integer = 12, fraction = 2) @PositiveOrZero BigDecimal net,
        LocalDate paidOn,
        @NotNull(groups = OnUpdate.class) Long version) {
}
