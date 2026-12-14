package lk.timbertrack.finance.fr47_wages.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import lk.timbertrack.core.persistence.BaseEntity;
import lk.timbertrack.core.persistence.HasApproval;
import lk.timbertrack.core.persistence.HasStatus;

/**
 * Table finance.wage_adjustments (FR-47 Wages).
 * Columns match the Flyway migration in src/main/resources/db/migration. Change both together.
 * Base columns (id, version, created_*, updated_*) come from {@link BaseEntity}.
 */
@Entity
@Table(name = "wage_adjustments", schema = "finance")
public class WageAdjustment extends BaseEntity implements HasStatus, HasApproval {

    @Column(name = "wage_record_id", nullable = false)
    private Long wageRecordId; // FK -> finance.wage_records

    @Column(name = "amount", precision = 14, scale = 2)
    private BigDecimal amount;

    @Column(name = "reason")
    private String reason;

    @Column(name = "status")
    private String status;

    @Column(name = "approved_by")
    private Long approvedBy;

    public Long getWageRecordId() {
        return wageRecordId;
    }

    public void setWageRecordId(Long wageRecordId) {
        this.wageRecordId = wageRecordId;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }

    @Override
    public String getStatus() {
        return status;
    }

    @Override
    public void setStatus(String status) {
        this.status = status;
    }

    @Override
    public Long getApprovedBy() {
        return approvedBy;
    }

    @Override
    public void setApprovedBy(Long approvedBy) {
        this.approvedBy = approvedBy;
    }
}
