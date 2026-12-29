package lk.timbertrack.sawmill.fr24_log_receiving.api.dto;

import java.math.BigDecimal;
import java.time.Instant;

/** What the API returns for one sawmill.log_receipts row. Secret columns are never included. */
public record LogReceiptResponse(
        Long id,
        String receiptNo,
        Long tripId,
        Long yardLocationId,
        Instant receivedAt,
        Long receivedBy,
        Integer totalLogs,
        BigDecimal totalM3,
        Integer logsExpected,
        Integer logsRejected,
        String status,
        Long version,
        Instant createdAt,
        Long createdBy,
        Instant updatedAt,
        Long updatedBy) {
}
