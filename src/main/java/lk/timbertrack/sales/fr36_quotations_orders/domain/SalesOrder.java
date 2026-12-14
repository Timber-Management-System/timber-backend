package lk.timbertrack.sales.fr36_quotations_orders.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;
import lk.timbertrack.core.persistence.BaseEntity;
import lk.timbertrack.core.persistence.HasStatus;

/**
 * Table sales.sales_orders (FR-36 Quotations and orders).
 * Columns match the Flyway migration in src/main/resources/db/migration. Change both together.
 * Base columns (id, version, created_*, updated_*) come from {@link BaseEntity}.
 */
@Entity
@Table(name = "sales_orders", schema = "sales")
public class SalesOrder extends BaseEntity implements HasStatus {

    @Column(name = "order_no", nullable = false)
    private String orderNo;

    @Column(name = "customer_id", nullable = false)
    private Long customerId; // FK -> sales.customers

    @Column(name = "quotation_id")
    private Long quotationId; // FK -> sales.quotations

    @Column(name = "order_date")
    private LocalDate orderDate;

    @Column(name = "expected_date")
    private LocalDate expectedDate;

    @Column(name = "amount_lkr", precision = 14, scale = 2)
    private BigDecimal amountLkr;

    @Column(name = "status", nullable = false)
    private String status = "DRAFT";

    @Column(name = "cancel_reason")
    private String cancelReason;

    public String getOrderNo() {
        return orderNo;
    }

    public void setOrderNo(String orderNo) {
        this.orderNo = orderNo;
    }

    public Long getCustomerId() {
        return customerId;
    }

    public void setCustomerId(Long customerId) {
        this.customerId = customerId;
    }

    public Long getQuotationId() {
        return quotationId;
    }

    public void setQuotationId(Long quotationId) {
        this.quotationId = quotationId;
    }

    public LocalDate getOrderDate() {
        return orderDate;
    }

    public void setOrderDate(LocalDate orderDate) {
        this.orderDate = orderDate;
    }

    public LocalDate getExpectedDate() {
        return expectedDate;
    }

    public void setExpectedDate(LocalDate expectedDate) {
        this.expectedDate = expectedDate;
    }

    public BigDecimal getAmountLkr() {
        return amountLkr;
    }

    public void setAmountLkr(BigDecimal amountLkr) {
        this.amountLkr = amountLkr;
    }

    @Override
    public String getStatus() {
        return status;
    }

    @Override
    public void setStatus(String status) {
        this.status = status;
    }

    public String getCancelReason() {
        return cancelReason;
    }

    public void setCancelReason(String cancelReason) {
        this.cancelReason = cancelReason;
    }
}
