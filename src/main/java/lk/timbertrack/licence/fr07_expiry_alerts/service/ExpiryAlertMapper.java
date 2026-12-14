package lk.timbertrack.licence.fr07_expiry_alerts.service;

import lk.timbertrack.licence.fr07_expiry_alerts.api.dto.ExpiryAlertRequest;
import lk.timbertrack.licence.fr07_expiry_alerts.api.dto.ExpiryAlertResponse;
import lk.timbertrack.licence.fr07_expiry_alerts.domain.ExpiryAlert;

/** Plain Java mapping between ExpiryAlert and its DTOs. Add a field here when you add a column. */
public final class ExpiryAlertMapper {

    private ExpiryAlertMapper() {
    }

    public static ExpiryAlertResponse toResponse(ExpiryAlert e) {
        return new ExpiryAlertResponse(
                e.getId(),
                e.getDocumentKind(),
                e.getDocumentId(),
                e.getExpiresOn(),
                e.getThresholdDays(),
                e.getSentAt(),
                e.getAcknowledgedBy(),
                e.getVersion(),
                e.getCreatedAt(),
                e.getCreatedBy(),
                e.getUpdatedAt(),
                e.getUpdatedBy());
    }

    /** Copies the non-null request fields onto the entity (create and partial update). */
    public static void apply(ExpiryAlertRequest r, ExpiryAlert e) {
        if (r.documentKind() != null) {
            e.setDocumentKind(r.documentKind());
        }
        if (r.documentId() != null) {
            e.setDocumentId(r.documentId());
        }
        if (r.expiresOn() != null) {
            e.setExpiresOn(r.expiresOn());
        }
        if (r.thresholdDays() != null) {
            e.setThresholdDays(r.thresholdDays());
        }
        if (r.sentAt() != null) {
            e.setSentAt(r.sentAt());
        }
    }
}
