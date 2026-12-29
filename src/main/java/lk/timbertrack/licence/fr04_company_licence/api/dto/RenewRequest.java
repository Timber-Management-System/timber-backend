package lk.timbertrack.licence.fr04_company_licence.api.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

/** FR-04.4: the new period. The previous period stays in the history. */
public record RenewRequest(@NotNull LocalDate issueDate, @NotNull LocalDate expiryDate, @Size(max = 500) String reason) {
}
