package lk.timbertrack.finance.fr48_accounting_export.api.dto;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/**
 * What the API returns for one finance.accounting_config row. Secret columns are never included.
 */
public record AccountingConfigResponse(
    Long id,
    String targetFormat,
    Integer periodCloseDay,
    Boolean active,
    String accountingSystem,
    String exportMode,
    List<String> scopes,
    LocalDate periodStart,
    LocalDate periodEnd,
    String schedule,
    Long version,
    Instant createdAt,
    Long createdBy,
    Instant updatedAt,
    Long updatedBy) {
}
