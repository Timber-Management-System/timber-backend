package lk.timbertrack.sawmill.fr26_production_output.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;
import lk.timbertrack.core.persistence.BaseEntity;
import lk.timbertrack.core.persistence.HasStatus;

/**
 * Table sawmill.production_outputs (FR-26 Production output).
 * Columns match the Flyway migration in src/main/resources/db/migration. Change both together.
 * Base columns (id, version, created_*, updated_*) come from {@link BaseEntity}.
 */
@Entity
@Table(name = "production_outputs", schema = "sawmill")
public class ProductionOutput extends BaseEntity implements HasStatus {

    @Column(name = "output_no", nullable = false)
    private String outputNo;

    @Column(name = "order_id")
    private Long orderId; // FK -> sawmill.processing_orders

    @Column(name = "batch_no", nullable = false)
    private String batchNo;

    @Column(name = "produced_on")
    private LocalDate producedOn;

    @Column(name = "shift")
    private String shift;

    @Column(name = "total_m3", precision = 12, scale = 3)
    private BigDecimal totalM3;

    @Column(name = "recovery_pct", precision = 5, scale = 2)
    private BigDecimal recoveryPct;

    @Column(name = "status", nullable = false)
    private String status = "DRAFT";

    public String getOutputNo() {
        return outputNo;
    }

    public void setOutputNo(String outputNo) {
        this.outputNo = outputNo;
    }

    public Long getOrderId() {
        return orderId;
    }

    public void setOrderId(Long orderId) {
        this.orderId = orderId;
    }

    public String getBatchNo() {
        return batchNo;
    }

    public void setBatchNo(String batchNo) {
        this.batchNo = batchNo;
    }

    public LocalDate getProducedOn() {
        return producedOn;
    }

    public void setProducedOn(LocalDate producedOn) {
        this.producedOn = producedOn;
    }

    public String getShift() {
        return shift;
    }

    public void setShift(String shift) {
        this.shift = shift;
    }

    public BigDecimal getTotalM3() {
        return totalM3;
    }

    public void setTotalM3(BigDecimal totalM3) {
        this.totalM3 = totalM3;
    }

    public BigDecimal getRecoveryPct() {
        return recoveryPct;
    }

    public void setRecoveryPct(BigDecimal recoveryPct) {
        this.recoveryPct = recoveryPct;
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
