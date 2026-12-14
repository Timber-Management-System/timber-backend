package lk.timbertrack.transport.fr21_delivery_notes.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import lk.timbertrack.core.persistence.BaseEntity;

/**
 * Table transport.delivery_notes (FR-21 Delivery notes).
 * Columns match the Flyway migration in src/main/resources/db/migration. Change both together.
 * Base columns (id, version, created_*, updated_*) come from {@link BaseEntity}.
 */
@Entity
@Table(name = "delivery_notes", schema = "transport")
public class DeliveryNote extends BaseEntity {

    @Column(name = "note_no", nullable = false)
    private String noteNo;

    @Column(name = "trip_id", nullable = false)
    private Long tripId; // FK -> transport.trips

    @Column(name = "received_by")
    private String receivedBy;

    @Column(name = "received_at")
    private Instant receivedAt;

    @Column(name = "received_m3", precision = 12, scale = 3)
    private BigDecimal receivedM3;

    @Column(name = "received_logs")
    private Integer receivedLogs;

    @Column(name = "file_id")
    private Long fileId; // FK -> admin.files

    public String getNoteNo() {
        return noteNo;
    }

    public void setNoteNo(String noteNo) {
        this.noteNo = noteNo;
    }

    public Long getTripId() {
        return tripId;
    }

    public void setTripId(Long tripId) {
        this.tripId = tripId;
    }

    public String getReceivedBy() {
        return receivedBy;
    }

    public void setReceivedBy(String receivedBy) {
        this.receivedBy = receivedBy;
    }

    public Instant getReceivedAt() {
        return receivedAt;
    }

    public void setReceivedAt(Instant receivedAt) {
        this.receivedAt = receivedAt;
    }

    public BigDecimal getReceivedM3() {
        return receivedM3;
    }

    public void setReceivedM3(BigDecimal receivedM3) {
        this.receivedM3 = receivedM3;
    }

    public Integer getReceivedLogs() {
        return receivedLogs;
    }

    public void setReceivedLogs(Integer receivedLogs) {
        this.receivedLogs = receivedLogs;
    }

    public Long getFileId() {
        return fileId;
    }

    public void setFileId(Long fileId) {
        this.fileId = fileId;
    }
}
