package lk.timbertrack.finance.fr47_wages.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;

/** S-18.20 One worker's week. weekStart may be any day of the week; it is stored as the Monday. */
public record WageInput(
        @NotBlank @Size(max = 64) String workerId,
        @NotNull LocalDate weekStart,
        @NotNull BigDecimal daysWorked,
        @NotNull BigDecimal dailyRate,
        @NotNull BigDecimal otHours,
        @NotNull BigDecimal otRate,
        @NotNull BigDecimal allowances,
        @NotNull BigDecimal deductions) {
}
