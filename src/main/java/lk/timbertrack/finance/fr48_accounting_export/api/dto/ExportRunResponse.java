package lk.timbertrack.finance.fr48_accounting_export.api.dto;

import java.time.Instant;
import java.time.LocalDate;

/** What the API returns for one finance.export_runs row. Secret columns are never included. */
public record ExportRunResponse(
        Long id,
        Long configId,
        LocalDate periodStart,
        LocalDate periodEnd,
        Long fileId,
        Integer rowCount,
        String status,
        Long rerunOf,
        Long approvedBy,
        Long version,
        Instant createdAt,
        Long createdBy,
        Instant updatedAt,
        Long updatedBy) {
}
