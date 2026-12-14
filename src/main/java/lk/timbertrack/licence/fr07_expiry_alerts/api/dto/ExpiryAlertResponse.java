package lk.timbertrack.licence.fr07_expiry_alerts.api.dto;

import java.time.Instant;
import java.time.LocalDate;

/** What the API returns for one licence.expiry_alerts row. Secret columns are never included. */
public record ExpiryAlertResponse(
        Long id,
        String documentKind,
        Long documentId,
        LocalDate expiresOn,
        Integer thresholdDays,
        Instant sentAt,
        Long acknowledgedBy,
        Long version,
        Instant createdAt,
        Long createdBy,
        Instant updatedAt,
        Long updatedBy) {
}
