package lk.timbertrack.transport.fr22_reconciliation.api.dto;

import java.math.BigDecimal;
import java.time.Instant;

/** What the API returns for one transport.reconciliations row. Secret columns are never included. */
public record ReconciliationResponse(
        Long id,
        Long tripId,
        BigDecimal expectedM3,
        BigDecimal receivedM3,
        BigDecimal differenceM3,
        BigDecimal differencePct,
        Integer loadedLogs,
        Integer receivedLogs,
        Integer missingLogs,
        String investigationCategory,
        String investigationNote,
        String status,
        String tripStatus,
        String reason,
        Long approvedBy,
        Instant approvedAt,
        Long version,
        Instant createdAt,
        Long createdBy,
        Instant updatedAt,
        Long updatedBy) {
}
