package lk.timbertrack.sales.fr39_invoicing_payments.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;
import lk.timbertrack.core.persistence.BaseEntity;
import lk.timbertrack.core.persistence.HasStatus;

/**
 * Table sales.payments (FR-39 Invoicing and payments).
 * Columns match the Flyway migration in src/main/resources/db/migration. Change both together.
 * Base columns (id, version, created_*, updated_*) come from {@link BaseEntity}.
 */
@Entity
@Table(name = "payments", schema = "sales")
public class Payment extends BaseEntity implements HasStatus {

    @Column(name = "receipt_no", nullable = false)
    private String receiptNo;

    @Column(name = "customer_id", nullable = false)
    private Long customerId; // FK -> sales.customers

    @Column(name = "paid_on")
    private LocalDate paidOn;

    @Column(name = "amount", precision = 14, scale = 2)
    private BigDecimal amount;

    @Column(name = "method")
    private String method;

    @Column(name = "reference")
    private String reference;

    @Column(name = "status", nullable = false)
    private String status = "PENDING_CLEARANCE";

    @Column(name = "unallocated", precision = 14, scale = 2)
    private BigDecimal unallocated;

    public String getReceiptNo() {
        return receiptNo;
    }

    public void setReceiptNo(String receiptNo) {
        this.receiptNo = receiptNo;
    }

    public Long getCustomerId() {
        return customerId;
    }

    public void setCustomerId(Long customerId) {
        this.customerId = customerId;
    }

    public LocalDate getPaidOn() {
        return paidOn;
    }

    public void setPaidOn(LocalDate paidOn) {
        this.paidOn = paidOn;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public String getMethod() {
        return method;
    }

    public void setMethod(String method) {
        this.method = method;
    }

    public String getReference() {
        return reference;
    }

    public void setReference(String reference) {
        this.reference = reference;
    }

    @Override
    public String getStatus() {
        return status;
    }

    @Override
    public void setStatus(String status) {
        this.status = status;
    }

    public BigDecimal getUnallocated() {
        return unallocated;
    }

    public void setUnallocated(BigDecimal unallocated) {
        this.unallocated = unallocated;
    }
}
