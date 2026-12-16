package lk.timbertrack.licence.fr07_expiry_alerts.api.dto;

import java.time.LocalDate;

/**
 * A licence or permit the alerts watch (frontend ExpiringDocument). id is "KIND-sourceId", for example "FELLING_PERMIT-12".
 * status INACTIVE = not alerted on (a permit that is rejected, expired, closed or still a draft).
 */
public record ExpiringDocumentView(String id, String reference, String kind, String sourceId, String holder, LocalDate issuedOn,
        LocalDate expiresOn, String status) {
}
