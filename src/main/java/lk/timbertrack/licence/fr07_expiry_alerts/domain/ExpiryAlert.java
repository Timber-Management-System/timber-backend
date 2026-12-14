package lk.timbertrack.licence.fr07_expiry_alerts.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;
import lk.timbertrack.core.persistence.BaseEntity;

/**
 * Table licence.expiry_alerts (FR-07 Expiry alerts).
 * Columns match the Flyway migration in src/main/resources/db/migration. Change both together.
 * Base columns (id, version, created_*, updated_*) come from {@link BaseEntity}.
 */
@Entity
@Table(name = "expiry_alerts", schema = "licence")
public class ExpiryAlert extends BaseEntity {

    @Column(name = "document_kind", nullable = false)
    private String documentKind;

    @Column(name = "document_id", nullable = false)
    private Long documentId;

    @Column(name = "expires_on", nullable = false)
    private LocalDate expiresOn;

    @Column(name = "threshold_days", nullable = false)
    private Integer thresholdDays;

    @Column(name = "sent_at")
    private Instant sentAt;

    @Column(name = "acknowledged_by")
    private Long acknowledgedBy;

    public String getDocumentKind() {
        return documentKind;
    }

    public void setDocumentKind(String documentKind) {
        this.documentKind = documentKind;
    }

    public Long getDocumentId() {
        return documentId;
    }

    public void setDocumentId(Long documentId) {
        this.documentId = documentId;
    }

    public LocalDate getExpiresOn() {
        return expiresOn;
    }

    public void setExpiresOn(LocalDate expiresOn) {
        this.expiresOn = expiresOn;
    }

    public Integer getThresholdDays() {
        return thresholdDays;
    }

    public void setThresholdDays(Integer thresholdDays) {
        this.thresholdDays = thresholdDays;
    }

    public Instant getSentAt() {
        return sentAt;
    }

    public void setSentAt(Instant sentAt) {
        this.sentAt = sentAt;
    }

    public Long getAcknowledgedBy() {
        return acknowledgedBy;
    }

    public void setAcknowledgedBy(Long acknowledgedBy) {
        this.acknowledgedBy = acknowledgedBy;
    }
}
