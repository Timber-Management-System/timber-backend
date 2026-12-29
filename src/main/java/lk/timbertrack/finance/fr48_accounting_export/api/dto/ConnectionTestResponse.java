package lk.timbertrack.finance.fr48_accounting_export.api.dto;

import java.time.Instant;

/** Result of POST /finance/accounting-export/connection/test (ConnectionTestResult). */
public record ConnectionTestResponse(
    boolean ok,
    Instant checkedAt,
    long latencyMs,
    String system,
    String mode,
    String messageKey) {
}
