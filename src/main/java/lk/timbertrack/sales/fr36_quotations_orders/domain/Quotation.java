package lk.timbertrack.sales.fr36_quotations_orders.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;
import lk.timbertrack.core.persistence.BaseEntity;
import lk.timbertrack.core.persistence.HasApproval;
import lk.timbertrack.core.persistence.HasStatus;

/**
 * Table sales.quotations (FR-36 Quotations and orders).
 * Columns match the Flyway migration in src/main/resources/db/migration. Change both together.
 * Base columns (id, version, created_*, updated_*) come from {@link BaseEntity}.
 */
@Entity
@Table(name = "quotations", schema = "sales")
public class Quotation extends BaseEntity implements HasStatus, HasApproval {

    @Column(name = "quote_no", nullable = false)
    private String quoteNo;

    @Column(name = "customer_id", nullable = false)
    private Long customerId; // FK -> sales.customers

    @Column(name = "quote_date")
    private LocalDate quoteDate;

    @Column(name = "valid_until")
    private LocalDate validUntil;

    @Column(name = "discount_pct", precision = 5, scale = 2)
    private BigDecimal discountPct;

    @Column(name = "total_lkr", precision = 14, scale = 2)
    private BigDecimal totalLkr;

    @Column(name = "status", nullable = false)
    private String status = "DRAFT";

    @Column(name = "approved_by")
    private Long approvedBy;

    public String getQuoteNo() {
        return quoteNo;
    }

    public void setQuoteNo(String quoteNo) {
        this.quoteNo = quoteNo;
    }

    public Long getCustomerId() {
        return customerId;
    }

    public void setCustomerId(Long customerId) {
        this.customerId = customerId;
    }

    public LocalDate getQuoteDate() {
        return quoteDate;
    }

    public void setQuoteDate(LocalDate quoteDate) {
        this.quoteDate = quoteDate;
    }

    public LocalDate getValidUntil() {
        return validUntil;
    }

    public void setValidUntil(LocalDate validUntil) {
        this.validUntil = validUntil;
    }

    public BigDecimal getDiscountPct() {
        return discountPct;
    }

    public void setDiscountPct(BigDecimal discountPct) {
        this.discountPct = discountPct;
    }

    public BigDecimal getTotalLkr() {
        return totalLkr;
    }

    public void setTotalLkr(BigDecimal totalLkr) {
        this.totalLkr = totalLkr;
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
