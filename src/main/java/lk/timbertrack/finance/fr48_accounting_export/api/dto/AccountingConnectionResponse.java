package lk.timbertrack.finance.fr48_accounting_export.api.dto;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/** Frontend-aligned connection settings view (AccountingConnectionConfig). */
public record AccountingConnectionResponse(
    Long id,
    String system,
    String mode,
    List<String> scopes,
    LocalDate periodStart,
    LocalDate periodEnd,
    String schedule,
    Instant updatedAt,
    String updatedBy,
    Long version) {
}
