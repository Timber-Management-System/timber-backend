package lk.timbertrack.sawmill.fr24_log_receiving.api.dto;

import java.math.BigDecimal;
import java.time.Instant;

/** What the API returns for one sawmill.log_receipt_lines row. Secret columns are never included. */
public record LogReceiptLineResponse(
        Long id,
        Long receiptId,
        Long logId,
        BigDecimal lengthM,
        BigDecimal girthCm,
        BigDecimal volumeM3,
        String grade,
        String condition,
        boolean voided,
        String voidReason,
        Long version,
        Instant createdAt,
        Long createdBy,
        Instant updatedAt,
        Long updatedBy) {
}
