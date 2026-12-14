package lk.timbertrack.transport.fr21_delivery_notes.api.dto;

import java.math.BigDecimal;
import java.time.Instant;

/** What the API returns for one transport.delivery_notes row. Secret columns are never included. */
public record DeliveryNoteResponse(
        Long id,
        String noteNo,
        Long tripId,
        String receivedBy,
        Instant receivedAt,
        BigDecimal receivedM3,
        Integer receivedLogs,
        Long fileId,
        Long version,
        Instant createdAt,
        Long createdBy,
        Instant updatedAt,
        Long updatedBy) {
}
