package lk.timbertrack.inventory.fr32_stock_take_alerts.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import lk.timbertrack.core.persistence.BaseEntity;
import lk.timbertrack.core.persistence.HasStatus;

/**
 * Table inventory.stock_take_counts (FR-32 Stock take and alerts).
 * Columns match the Flyway migration in src/main/resources/db/migration. Change both together.
 * Base columns (id, version, created_*, updated_*) come from {@link BaseEntity}.
 */
@Entity
@Table(name = "stock_take_counts", schema = "inventory")
public class StockTakeCount extends BaseEntity implements HasStatus {

    @Column(name = "session_id", nullable = false)
    private Long sessionId; // FK -> inventory.stock_take_sessions

    @Column(name = "item_id")
    private Long itemId; // FK -> inventory.stock_items

    @Column(name = "system_m3", precision = 12, scale = 3)
    private BigDecimal systemM3;

    @Column(name = "physical_m3", precision = 12, scale = 3)
    private BigDecimal physicalM3;

    @Column(name = "variance_m3", precision = 12, scale = 3)
    private BigDecimal varianceM3;

    @Column(name = "variance_pct", precision = 5, scale = 2)
    private BigDecimal variancePct;

    @Column(name = "min_threshold_m3", precision = 12, scale = 3)
    private BigDecimal minThresholdM3;

    @Column(name = "decision_reason")
    private String decisionReason;

    @Column(name = "status")
    private String status;

    @Column(name = "counted_by")
    private Long countedBy;

    @Column(name = "counted_at")
    private Instant countedAt;

    @Column(name = "adjustment_id")
    private Long adjustmentId;

    public Long getSessionId() {
        return sessionId;
    }

    public void setSessionId(Long sessionId) {
        this.sessionId = sessionId;
    }

    public Long getItemId() {
        return itemId;
    }

    public void setItemId(Long itemId) {
        this.itemId = itemId;
    }

    public BigDecimal getSystemM3() {
        return systemM3;
    }

    public void setSystemM3(BigDecimal systemM3) {
        this.systemM3 = systemM3;
    }

    public BigDecimal getPhysicalM3() {
        return physicalM3;
    }

    public void setPhysicalM3(BigDecimal physicalM3) {
        this.physicalM3 = physicalM3;
    }

    public BigDecimal getVarianceM3() {
        return varianceM3;
    }

    public void setVarianceM3(BigDecimal varianceM3) {
        this.varianceM3 = varianceM3;
    }

    public BigDecimal getVariancePct() {
        return variancePct;
    }

    public void setVariancePct(BigDecimal variancePct) {
        this.variancePct = variancePct;
    }

    public BigDecimal getMinThresholdM3() {
        return minThresholdM3;
    }

    public void setMinThresholdM3(BigDecimal minThresholdM3) {
        this.minThresholdM3 = minThresholdM3;
    }

    public String getDecisionReason() {
        return decisionReason;
    }

    public void setDecisionReason(String decisionReason) {
        this.decisionReason = decisionReason;
    }

    @Override
    public String getStatus() {
        return status;
    }

    @Override
    public void setStatus(String status) {
        this.status = status;
    }

    public Long getCountedBy() {
        return countedBy;
    }

    public void setCountedBy(Long countedBy) {
        this.countedBy = countedBy;
    }

    public Instant getCountedAt() {
        return countedAt;
    }

    public void setCountedAt(Instant countedAt) {
        this.countedAt = countedAt;
    }

    public Long getAdjustmentId() {
        return adjustmentId;
    }

    public void setAdjustmentId(Long adjustmentId) {
        this.adjustmentId = adjustmentId;
    }
}

