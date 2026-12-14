package lk.timbertrack.finance.fr48_accounting_export.api.dto;

import java.time.Instant;

/** What the API returns for one finance.accounting_config row. Secret columns are never included. */
public record AccountingConfigResponse(
        Long id,
        String targetFormat,
        Integer periodCloseDay,
        Boolean active,
        Long version,
        Instant createdAt,
        Long createdBy,
        Instant updatedAt,
        Long updatedBy) {
}
