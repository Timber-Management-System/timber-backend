package lk.timbertrack.sales.fr40_credit_control.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import lk.timbertrack.core.persistence.BaseEntity;
import lk.timbertrack.core.persistence.HasApproval;
import lk.timbertrack.core.persistence.HasStatus;

/**
 * Table sales.credit_overrides (FR-40 Credit control).
 * Columns match the Flyway migration in src/main/resources/db/migration. Change both together.
 * Base columns (id, version, created_*, updated_*) come from {@link BaseEntity}.
 */
@Entity
@Table(name = "credit_overrides", schema = "sales")
public class CreditOverride extends BaseEntity implements HasStatus, HasApproval {

    @Column(name = "customer_id", nullable = false)
    private Long customerId; // FK -> sales.customers

    @Column(name = "order_id")
    private Long orderId; // FK -> sales.sales_orders

    @Column(name = "amount_lkr", precision = 14, scale = 2)
    private BigDecimal amountLkr;

    @Column(name = "reason")
    private String reason;

    @Column(name = "status", nullable = false)
    private String status = "PENDING";

    @Column(name = "requested_by")
    private Long requestedBy;

    @Column(name = "approved_by")
    private Long approvedBy;

    public Long getCustomerId() {
        return customerId;
    }

    public void setCustomerId(Long customerId) {
        this.customerId = customerId;
    }

    public Long getOrderId() {
        return orderId;
    }

    public void setOrderId(Long orderId) {
        this.orderId = orderId;
    }

    public BigDecimal getAmountLkr() {
        return amountLkr;
    }

    public void setAmountLkr(BigDecimal amountLkr) {
        this.amountLkr = amountLkr;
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

    public Long getRequestedBy() {
        return requestedBy;
    }

    public void setRequestedBy(Long requestedBy) {
        this.requestedBy = requestedBy;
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
