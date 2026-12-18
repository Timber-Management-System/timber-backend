package lk.timbertrack.sawmill.fr25_processing_orders.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import lk.timbertrack.core.persistence.BaseEntity;

/**
 * Table sawmill.processing_inputs (FR-25 Processing orders).
 * Columns match the Flyway migration in src/main/resources/db/migration. Change both together.
 * Base columns (id, version, created_*, updated_*) come from {@link BaseEntity}.
 */
@Entity
@Table(name = "processing_inputs", schema = "sawmill")
public class ProcessingInput extends BaseEntity {

    @Column(name = "order_id", nullable = false)
    private Long orderId; // FK -> sawmill.processing_orders

    @Column(name = "log_id")
    private Long logId;

    @Column(name = "volume_m3", precision = 12, scale = 3)
    private BigDecimal volumeM3;

    @Column(name = "issued_at")
    private Instant issuedAt;

    @Column(name = "voided", nullable = false)
    private boolean voided;

    @Column(name = "allocated", nullable = false)
    private boolean allocated;

    public Long getOrderId() {
        return orderId;
    }

    public void setOrderId(Long orderId) {
        this.orderId = orderId;
    }

    public Long getLogId() {
        return logId;
    }

    public void setLogId(Long logId) {
        this.logId = logId;
    }

    public BigDecimal getVolumeM3() {
        return volumeM3;
    }

    public void setVolumeM3(BigDecimal volumeM3) {
        this.volumeM3 = volumeM3;
    }

    public Instant getIssuedAt() {
        return issuedAt;
    }

    public void setIssuedAt(Instant issuedAt) {
        this.issuedAt = issuedAt;
    }

    public boolean isVoided() { return voided; }
    public void setVoided(boolean voided) { this.voided = voided; }

    public boolean isAllocated() { return allocated; }
    public void setAllocated(boolean allocated) { this.allocated = allocated; }

}
