package lk.timbertrack.licence.fr07_expiry_alerts.api.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.time.Instant;
import java.time.LocalDate;

/**
 * One alert (frontend ExpiryAlert). threshold is 30, 14, 7 or "EXPIRED"; severity notice, urgent, critical or expired.
 * acknowledgedAt and acknowledgedBy are sent as null until someone acknowledges it.
 */
public record ExpiryAlertView(
        String id,
        String documentId,
        String documentRef,
        String documentKind,
        String holder,
        LocalDate expiresOn,
        Object threshold,
        String severity,
        Instant generatedAt,
        Integer daysRemainingAtGeneration,
        String notificationStatus,
        @JsonInclude(JsonInclude.Include.ALWAYS) Instant acknowledgedAt,
        @JsonInclude(JsonInclude.Include.ALWAYS) String acknowledgedBy) {
}
