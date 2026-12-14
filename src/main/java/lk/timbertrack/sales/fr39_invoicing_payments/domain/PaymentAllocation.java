package lk.timbertrack.sales.fr39_invoicing_payments.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import lk.timbertrack.core.persistence.BaseEntity;

/**
 * Table sales.payment_allocations (FR-39 Invoicing and payments).
 * Columns match the Flyway migration in src/main/resources/db/migration. Change both together.
 * Base columns (id, version, created_*, updated_*) come from {@link BaseEntity}.
 */
@Entity
@Table(name = "payment_allocations", schema = "sales")
public class PaymentAllocation extends BaseEntity {

    @Column(name = "payment_id", nullable = false)
    private Long paymentId; // FK -> sales.payments

    @Column(name = "invoice_id")
    private Long invoiceId; // FK -> sales.invoices

    @Column(name = "amount", precision = 14, scale = 2)
    private BigDecimal amount;

    @Column(name = "allocated_at")
    private Instant allocatedAt;

    public Long getPaymentId() {
        return paymentId;
    }

    public void setPaymentId(Long paymentId) {
        this.paymentId = paymentId;
    }

    public Long getInvoiceId() {
        return invoiceId;
    }

    public void setInvoiceId(Long invoiceId) {
        this.invoiceId = invoiceId;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public Instant getAllocatedAt() {
        return allocatedAt;
    }

    public void setAllocatedAt(Instant allocatedAt) {
        this.allocatedAt = allocatedAt;
    }
}
