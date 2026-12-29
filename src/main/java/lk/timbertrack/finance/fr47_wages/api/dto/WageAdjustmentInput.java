package lk.timbertrack.finance.fr47_wages.api.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

/** A correction of a wage record: the new values and a reason of 10+ characters (BR-09). */
public record WageAdjustmentInput(
        @NotNull BigDecimal daysWorked,
        @NotNull BigDecimal dailyRate,
        @NotNull BigDecimal otHours,
        @NotNull BigDecimal otRate,
        @NotNull BigDecimal allowances,
        @NotNull BigDecimal deductions,
        @Size(max = 500) String reason) {
}
