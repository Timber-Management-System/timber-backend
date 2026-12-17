package lk.timbertrack.sawmill.fr24_log_receiving.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import lk.timbertrack.core.persistence.BaseEntity;
import lk.timbertrack.core.persistence.HasStatus;

/**
 * Table sawmill.log_receipts (FR-24 Log receiving).
 * Columns match the Flyway migration in src/main/resources/db/migration. Change both together.
 * Base columns (id, version, created_*, updated_*) come from {@link BaseEntity}.
 */
@Entity
@Table(name = "log_receipts", schema = "sawmill")
public class LogReceipt extends BaseEntity implements HasStatus {

    @Column(name = "receipt_no", nullable = false)
    private String receiptNo;

    @Column(name = "trip_id")
    private Long tripId; // FK -> transport.trips

    @Column(name = "yard_location_id")
    private Long yardLocationId; // FK -> inventory.locations

    @Column(name = "received_at")
    private Instant receivedAt;

    @Column(name = "received_by")
    private Long receivedBy;

    @Column(name = "total_logs")
    private Integer totalLogs;

    @Column(name = "total_m3", precision = 12, scale = 3)
    private BigDecimal totalM3;

    @Column(name = "logs_expected")
    private Integer logsExpected = 0;

    @Column(name = "logs_rejected")
    private Integer logsRejected = 0;

    @Column(name = "status", nullable = false)
    private String status = "PENDING";

    public String getReceiptNo() {
        return receiptNo;
    }

    public void setReceiptNo(String receiptNo) {
        this.receiptNo = receiptNo;
    }

    public Long getTripId() {
        return tripId;
    }

    public void setTripId(Long tripId) {
        this.tripId = tripId;
    }

    public Long getYardLocationId() {
        return yardLocationId;
    }

    public void setYardLocationId(Long yardLocationId) {
        this.yardLocationId = yardLocationId;
    }

    public Instant getReceivedAt() {
        return receivedAt;
    }

    public void setReceivedAt(Instant receivedAt) {
        this.receivedAt = receivedAt;
    }

    public Long getReceivedBy() {
        return receivedBy;
    }

    public void setReceivedBy(Long receivedBy) {
        this.receivedBy = receivedBy;
    }

    public Integer getTotalLogs() {
        return totalLogs;
    }

    public void setTotalLogs(Integer totalLogs) {
        this.totalLogs = totalLogs;
    }

    public BigDecimal getTotalM3() {
        return totalM3;
    }

    public void setTotalM3(BigDecimal totalM3) {
        this.totalM3 = totalM3;
    }

    public Integer getLogsExpected() {
        return logsExpected;
    }

    public void setLogsExpected(Integer logsExpected) {
        this.logsExpected = logsExpected;
    }

    public Integer getLogsRejected() {
        return logsRejected;
    }

    public void setLogsRejected(Integer logsRejected) {
        this.logsRejected = logsRejected;
    }

    @Override
    public String getStatus() {
        return status;
    }

    @Override
    public void setStatus(String status) {
        this.status = status;
    }
}
