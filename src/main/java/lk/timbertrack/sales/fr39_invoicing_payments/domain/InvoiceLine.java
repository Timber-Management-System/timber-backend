package lk.timbertrack.sales.fr39_invoicing_payments.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import lk.timbertrack.core.persistence.BaseEntity;

/**
 * Table sales.invoice_lines (FR-39 Invoicing and payments).
 * Columns match the Flyway migration in src/main/resources/db/migration. Change both together.
 * Base columns (id, version, created_*, updated_*) come from {@link BaseEntity}.
 */
@Entity
@Table(name = "invoice_lines", schema = "sales")
public class InvoiceLine extends BaseEntity {

    @Column(name = "invoice_id", nullable = false)
    private Long invoiceId; // FK -> sales.invoices

    @Column(name = "species_id")
    private Long speciesId; // FK -> admin.species

    @Column(name = "grade")
    private String grade;

    @Column(name = "quantity_m3", precision = 12, scale = 3)
    private BigDecimal quantityM3;

    @Column(name = "unit_price", precision = 14, scale = 2)
    private BigDecimal unitPrice;

    @Column(name = "tax_rate", precision = 5, scale = 2)
    private BigDecimal taxRate;

    @Column(name = "line_total", precision = 14, scale = 2)
    private BigDecimal lineTotal;

    public Long getInvoiceId() {
        return invoiceId;
    }

    public void setInvoiceId(Long invoiceId) {
        this.invoiceId = invoiceId;
    }

    public Long getSpeciesId() {
        return speciesId;
    }

    public void setSpeciesId(Long speciesId) {
        this.speciesId = speciesId;
    }

    public String getGrade() {
        return grade;
    }

    public void setGrade(String grade) {
        this.grade = grade;
    }

    public BigDecimal getQuantityM3() {
        return quantityM3;
    }

    public void setQuantityM3(BigDecimal quantityM3) {
        this.quantityM3 = quantityM3;
    }

    public BigDecimal getUnitPrice() {
        return unitPrice;
    }

    public void setUnitPrice(BigDecimal unitPrice) {
        this.unitPrice = unitPrice;
    }

    public BigDecimal getTaxRate() {
        return taxRate;
    }

    public void setTaxRate(BigDecimal taxRate) {
        this.taxRate = taxRate;
    }

    public BigDecimal getLineTotal() {
        return lineTotal;
    }

    public void setLineTotal(BigDecimal lineTotal) {
        this.lineTotal = lineTotal;
    }
}
