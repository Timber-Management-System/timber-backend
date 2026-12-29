package lk.timbertrack.sales.fr41_returns_complaints.api.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

/** S-23.5 Proposed resolution. amount is the credit note value (incl. VAT) and only counts for CREDIT_NOTE. */
public record ResolutionInput(@NotNull @Pattern(regexp = "CREDIT_NOTE|REPLACEMENT|NO_ACTION") String type, BigDecimal amount,
        @NotNull @Size(max = 2000) String note) {
}
