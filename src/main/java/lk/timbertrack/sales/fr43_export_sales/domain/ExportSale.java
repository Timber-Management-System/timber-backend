package lk.timbertrack.sales.fr43_export_sales.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;
import lk.timbertrack.core.persistence.BaseEntity;
import lk.timbertrack.core.persistence.HasStatus;

/**
 * Table sales.export_sales (FR-43 Export sales).
 * Columns match the Flyway migration in src/main/resources/db/migration. Change both together.
 * Base columns (id, version, created_*, updated_*) come from {@link BaseEntity}.
 */
@Entity
@Table(name = "export_sales", schema = "sales")
public class ExportSale extends BaseEntity implements HasStatus {

    @Column(name = "reference", nullable = false)
    private String reference;

    @Column(name = "order_id")
    private Long orderId; // FK -> sales.sales_orders

    @Column(name = "customer_id", nullable = false)
    private Long customerId; // FK -> sales.customers

    @Column(name = "destination")
    private String destination;

    @Column(name = "incoterm")
    private String incoterm;

    @Column(name = "currency")
    private String currency;

    @Column(name = "total_value", precision = 14, scale = 2)
    private BigDecimal totalValue;

    @Column(name = "container_no")
    private String containerNo;

    @Column(name = "etd")
    private LocalDate etd;

    @Column(name = "status", nullable = false)
    private String status = "DRAFT";

    @Column(name = "doc_status")
    private String docStatus;

    public String getReference() {
        return reference;
    }

    public void setReference(String reference) {
        this.reference = reference;
    }

    public Long getOrderId() {
        return orderId;
    }

    public void setOrderId(Long orderId) {
        this.orderId = orderId;
    }

    public Long getCustomerId() {
        return customerId;
    }

    public void setCustomerId(Long customerId) {
        this.customerId = customerId;
    }

    public String getDestination() {
        return destination;
    }

    public void setDestination(String destination) {
        this.destination = destination;
    }

    public String getIncoterm() {
        return incoterm;
    }

    public void setIncoterm(String incoterm) {
        this.incoterm = incoterm;
    }

    public String getCurrency() {
        return currency;
    }

    public void setCurrency(String currency) {
        this.currency = currency;
    }

    public BigDecimal getTotalValue() {
        return totalValue;
    }

    public void setTotalValue(BigDecimal totalValue) {
        this.totalValue = totalValue;
    }

    public String getContainerNo() {
        return containerNo;
    }

    public void setContainerNo(String containerNo) {
        this.containerNo = containerNo;
    }

    public LocalDate getEtd() {
        return etd;
    }

    public void setEtd(LocalDate etd) {
        this.etd = etd;
    }

    @Override
    public String getStatus() {
        return status;
    }

    @Override
    public void setStatus(String status) {
        this.status = status;
    }

    public String getDocStatus() {
        return docStatus;
    }

    public void setDocStatus(String docStatus) {
        this.docStatus = docStatus;
    }
}
