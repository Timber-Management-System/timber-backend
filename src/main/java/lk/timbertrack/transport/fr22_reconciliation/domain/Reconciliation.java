package lk.timbertrack.transport.fr22_reconciliation.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import lk.timbertrack.core.persistence.BaseEntity;
import lk.timbertrack.core.persistence.HasApproval;
import lk.timbertrack.core.persistence.HasStatus;

/**
 * Table transport.reconciliations (FR-22 Trip reconciliation).
 * Columns match the Flyway migration in src/main/resources/db/migration. Change both together.
 * Base columns (id, version, created_*, updated_*) come from {@link BaseEntity}.
 */
@Entity
@Table(name = "reconciliations", schema = "transport")
public class Reconciliation extends BaseEntity implements HasStatus, HasApproval {

    @Column(name = "trip_id", nullable = false)
    private Long tripId; // FK -> transport.trips

    @Column(name = "expected_m3", precision = 12, scale = 3)
    private BigDecimal expectedM3;

    @Column(name = "received_m3", precision = 12, scale = 3)
    private BigDecimal receivedM3;

    @Column(name = "difference_m3", precision = 12, scale = 3)
    private BigDecimal differenceM3;

    @Column(name = "difference_pct", precision = 5, scale = 2)
    private BigDecimal differencePct;

    @Column(name = "loaded_logs")
    private Integer loadedLogs;

    @Column(name = "received_logs")
    private Integer receivedLogs;

    @Column(name = "missing_logs")
    private Integer missingLogs;

    @Column(name = "investigation_category")
    private String investigationCategory;

    @Column(name = "investigation_note")
    private String investigationNote;

    @Column(name = "status", nullable = false)
    private String status = "PENDING";

    @Column(name = "reason")
    private String reason;

    @Column(name = "approved_by")
    private Long approvedBy;

    @Column(name = "approved_at")
    private Instant approvedAt;

    public Long getTripId() {
        return tripId;
    }

    public void setTripId(Long tripId) {
        this.tripId = tripId;
    }

    public BigDecimal getExpectedM3() {
        return expectedM3;
    }

    public void setExpectedM3(BigDecimal expectedM3) {
        this.expectedM3 = expectedM3;
    }

    public BigDecimal getReceivedM3() {
        return receivedM3;
    }

    public void setReceivedM3(BigDecimal receivedM3) {
        this.receivedM3 = receivedM3;
    }

    public BigDecimal getDifferenceM3() {
        return differenceM3;
    }

    public void setDifferenceM3(BigDecimal differenceM3) {
        this.differenceM3 = differenceM3;
    }

    public BigDecimal getDifferencePct() {
        return differencePct;
    }

    public void setDifferencePct(BigDecimal differencePct) {
        this.differencePct = differencePct;
    }

    public Integer getLoadedLogs() {
        return loadedLogs;
    }

    public void setLoadedLogs(Integer loadedLogs) {
        this.loadedLogs = loadedLogs;
    }

    public Integer getReceivedLogs() {
        return receivedLogs;
    }

    public void setReceivedLogs(Integer receivedLogs) {
        this.receivedLogs = receivedLogs;
    }

    public Integer getMissingLogs() {
        return missingLogs;
    }

    public void setMissingLogs(Integer missingLogs) {
        this.missingLogs = missingLogs;
    }

    public String getInvestigationCategory() {
        return investigationCategory;
    }

    public void setInvestigationCategory(String investigationCategory) {
        this.investigationCategory = investigationCategory;
    }

    public String getInvestigationNote() {
        return investigationNote;
    }

    public void setInvestigationNote(String investigationNote) {
        this.investigationNote = investigationNote;
    }

    @Override
    public String getStatus() {
        return status;
    }

    @Override
    public void setStatus(String status) {
        this.status = status;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }

    @Override
    public Long getApprovedBy() {
        return approvedBy;
    }

    @Override
    public void setApprovedBy(Long approvedBy) {
        this.approvedBy = approvedBy;
    }

    public Instant getApprovedAt() {
        return approvedAt;
    }

    public void setApprovedAt(Instant approvedAt) {
        this.approvedAt = approvedAt;
    }

    @Override
    public void recordApprovedAt(Instant at) {
        this.approvedAt = at;
    }
}
