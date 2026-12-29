package lk.timbertrack.finance.fr48_accounting_export.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.util.List;

/** Body for PUT /finance/accounting-export/connection and POST /finance/accounting-export/connection/test. */
public record AccountingConnectionRequest(
    @NotBlank @Size(max = 32) String system,
    @NotBlank @Size(max = 32) String mode,
    @NotEmpty List<@NotBlank @Size(max = 32) String> scopes,
    @NotNull LocalDate periodStart,
    @NotNull LocalDate periodEnd,
    @NotBlank @Size(max = 32) String schedule,
    Long version) {
}
