package lk.timbertrack.finance.fr48_accounting_export.api.dto;

import jakarta.validation.constraints.Size;

/** Body for POST /finance/accounting-export/runs/{id}/retry. */
public record RetryExportRunRequest(
    @Size(max = 128) String idempotencyKey) {
}
