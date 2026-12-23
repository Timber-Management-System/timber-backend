package lk.timbertrack.finance.fr48_accounting_export.api.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.util.List;

/**
 * Typed request body for POST /finance/accounting-export/run and POST /finance/accounting-export/runs.
 * Accepts both the skeleton payload (configId, periodStart, periodEnd) and the full frontend payload.
 */
public record RunAccountingExportRequest(
    Long configId,
    @Size(max = 32) String system,
    @Size(max = 32) String mode,
    List<@Size(max = 32) String> scopes,
    @NotNull LocalDate periodStart,
    @NotNull LocalDate periodEnd,
    @Size(max = 32) String schedule,
    @Size(max = 128) String idempotencyKey,
    @Size(max = 200) String overlapReason) {
}
