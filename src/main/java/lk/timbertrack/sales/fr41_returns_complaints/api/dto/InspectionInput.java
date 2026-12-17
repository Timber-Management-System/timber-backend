package lk.timbertrack.sales.fr41_returns_complaints.api.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

/** S-23.4 Return inspection: how much came back in a usable state and what happens to it. */
public record InspectionInput(@NotNull BigDecimal acceptedM3, @NotNull @Pattern(regexp = "RESTOCK|REGRADE|WRITE_OFF") String condition,
        @Size(max = 2000) String notes) {
}
