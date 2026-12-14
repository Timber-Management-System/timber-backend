package lk.timbertrack.sawmill.fr26_production_output.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import lk.timbertrack.core.persistence.BaseEntity;

/**
 * Table sawmill.production_output_lines (FR-26 Production output).
 * Columns match the Flyway migration in src/main/resources/db/migration. Change both together.
 * Base columns (id, version, created_*, updated_*) come from {@link BaseEntity}.
 */
@Entity
@Table(name = "production_output_lines", schema = "sawmill")
public class ProductionOutputLine extends BaseEntity {

    @Column(name = "output_id", nullable = false)
    private Long outputId; // FK -> sawmill.production_outputs

    @Column(name = "product")
    private String product;

    @Column(name = "grade")
    private String grade;

    @Column(name = "thickness_mm")
    private Integer thicknessMm;

    @Column(name = "width_mm")
    private Integer widthMm;

    @Column(name = "length_m", precision = 5, scale = 2)
    private BigDecimal lengthM;

    @Column(name = "pieces")
    private Integer pieces;

    @Column(name = "volume_m3", precision = 12, scale = 3)
    private BigDecimal volumeM3;

    @Column(name = "stock_item_id")
    private Long stockItemId; // FK -> inventory.stock_items

    public Long getOutputId() {
        return outputId;
    }

    public void setOutputId(Long outputId) {
        this.outputId = outputId;
    }

    public String getProduct() {
        return product;
    }

    public void setProduct(String product) {
        this.product = product;
    }

    public String getGrade() {
        return grade;
    }

    public void setGrade(String grade) {
        this.grade = grade;
    }

    public Integer getThicknessMm() {
        return thicknessMm;
    }

    public void setThicknessMm(Integer thicknessMm) {
        this.thicknessMm = thicknessMm;
    }

    public Integer getWidthMm() {
        return widthMm;
    }

    public void setWidthMm(Integer widthMm) {
        this.widthMm = widthMm;
    }

    public BigDecimal getLengthM() {
        return lengthM;
    }

    public void setLengthM(BigDecimal lengthM) {
        this.lengthM = lengthM;
    }

    public Integer getPieces() {
        return pieces;
    }

    public void setPieces(Integer pieces) {
        this.pieces = pieces;
    }

    public BigDecimal getVolumeM3() {
        return volumeM3;
    }

    public void setVolumeM3(BigDecimal volumeM3) {
        this.volumeM3 = volumeM3;
    }

    public Long getStockItemId() {
        return stockItemId;
    }

    public void setStockItemId(Long stockItemId) {
        this.stockItemId = stockItemId;
    }
}
