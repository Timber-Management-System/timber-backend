package lk.timbertrack.sawmill.fr25_processing_orders.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import lk.timbertrack.core.persistence.BaseEntity;

/**
 * Table sawmill.planned_outputs (FR-25 Processing orders).
 * Columns match the Flyway migration in src/main/resources/db/migration. Change both together.
 * Base columns (id, version, created_*, updated_*) come from {@link BaseEntity}.
 */
@Entity
@Table(name = "planned_outputs", schema = "sawmill")
public class PlannedOutput extends BaseEntity {

    @Column(name = "order_id", nullable = false)
    private Long orderId; // FK -> sawmill.processing_orders

    @Column(name = "product")
    private String product;

    @Column(name = "size")
    private String size;

    @Column(name = "length_m", precision = 6, scale = 3)
    private BigDecimal lengthM;

    @Column(name = "quantity")
    private Integer quantity;

    @Column(name = "volume_m3", precision = 12, scale = 3)
    private BigDecimal volumeM3;

    @Column(name = "grade")
    private String grade;

    @Column(name = "width_mm", precision = 9, scale = 2)
    private BigDecimal widthMm;

    @Column(name = "thickness_mm", precision = 9, scale = 2)
    private BigDecimal thicknessMm;

    @Column(name = "voided", nullable = false)
    private boolean voided;

    public Long getOrderId() {
        return orderId;
    }

    public void setOrderId(Long orderId) {
        this.orderId = orderId;
    }

    public String getProduct() {
        return product;
    }

    public void setProduct(String product) {
        this.product = product;
    }

    public String getSize() {
        return size;
    }

    public void setSize(String size) {
        this.size = size;
    }

    public BigDecimal getLengthM() {
        return lengthM;
    }

    public void setLengthM(BigDecimal lengthM) {
        this.lengthM = lengthM;
    }

    public Integer getQuantity() {
        return quantity;
    }

    public void setQuantity(Integer quantity) {
        this.quantity = quantity;
    }

    public BigDecimal getVolumeM3() {
        return volumeM3;
    }

    public void setVolumeM3(BigDecimal volumeM3) {
        this.volumeM3 = volumeM3;
    }

    public String getGrade() { return grade; }
    public void setGrade(String grade) { this.grade = grade; }

    public BigDecimal getWidthMm() { return widthMm; }
    public void setWidthMm(BigDecimal widthMm) { this.widthMm = widthMm; }

    public BigDecimal getThicknessMm() { return thicknessMm; }
    public void setThicknessMm(BigDecimal thicknessMm) { this.thicknessMm = thicknessMm; }

    public boolean isVoided() { return voided; }
    public void setVoided(boolean voided) { this.voided = voided; }

}
