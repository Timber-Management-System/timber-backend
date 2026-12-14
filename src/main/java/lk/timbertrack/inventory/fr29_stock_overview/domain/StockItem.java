package lk.timbertrack.inventory.fr29_stock_overview.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import lk.timbertrack.core.persistence.BaseEntity;
import lk.timbertrack.core.persistence.HasStatus;

/**
 * Table inventory.stock_items (FR-29 Stock overview).
 * Columns match the Flyway migration in src/main/resources/db/migration. Change both together.
 * Base columns (id, version, created_*, updated_*) come from {@link BaseEntity}.
 */
@Entity
@Table(name = "stock_items", schema = "inventory")
public class StockItem extends BaseEntity implements HasStatus {

    @Column(name = "item_code", nullable = false)
    private String itemCode;

    @Column(name = "item_type")
    private String itemType;

    @Column(name = "species_id")
    private Long speciesId; // FK -> admin.species

    @Column(name = "grade")
    private String grade;

    @Column(name = "size")
    private String size;

    @Column(name = "length_m", precision = 5, scale = 2)
    private BigDecimal lengthM;

    @Column(name = "location_id")
    private Long locationId; // FK -> inventory.locations

    @Column(name = "batch_no")
    private String batchNo;

    @Column(name = "log_id")
    private Long logId; // FK -> felling.logs

    @Column(name = "on_hand_m3", nullable = false, precision = 12, scale = 3)
    private BigDecimal onHandM3 = BigDecimal.ZERO;

    @Column(name = "reserved_m3", nullable = false, precision = 12, scale = 3)
    private BigDecimal reservedM3 = BigDecimal.ZERO;

    @Column(name = "on_hand_qty", nullable = false)
    private Integer onHandQty = 0;

    @Column(name = "reserved_qty", nullable = false)
    private Integer reservedQty = 0;

    @Column(name = "min_threshold_m3", precision = 12, scale = 3)
    private BigDecimal minThresholdM3;

    @Column(name = "unit_cost", precision = 14, scale = 2)
    private BigDecimal unitCost;

    @Column(name = "status", nullable = false)
    private String status = "PENDING";

    public String getItemCode() {
        return itemCode;
    }

    public void setItemCode(String itemCode) {
        this.itemCode = itemCode;
    }

    public String getItemType() {
        return itemType;
    }

    public void setItemType(String itemType) {
        this.itemType = itemType;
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

    public Long getLocationId() {
        return locationId;
    }

    public void setLocationId(Long locationId) {
        this.locationId = locationId;
    }

    public String getBatchNo() {
        return batchNo;
    }

    public void setBatchNo(String batchNo) {
        this.batchNo = batchNo;
    }

    public Long getLogId() {
        return logId;
    }

    public void setLogId(Long logId) {
        this.logId = logId;
    }

    public BigDecimal getOnHandM3() {
        return onHandM3;
    }

    public void setOnHandM3(BigDecimal onHandM3) {
        this.onHandM3 = onHandM3;
    }

    public BigDecimal getReservedM3() {
        return reservedM3;
    }

    public void setReservedM3(BigDecimal reservedM3) {
        this.reservedM3 = reservedM3;
    }

    public Integer getOnHandQty() {
        return onHandQty;
    }

    public void setOnHandQty(Integer onHandQty) {
        this.onHandQty = onHandQty;
    }

    public Integer getReservedQty() {
        return reservedQty;
    }

    public void setReservedQty(Integer reservedQty) {
        this.reservedQty = reservedQty;
    }

    public BigDecimal getMinThresholdM3() {
        return minThresholdM3;
    }

    public void setMinThresholdM3(BigDecimal minThresholdM3) {
        this.minThresholdM3 = minThresholdM3;
    }

    public BigDecimal getUnitCost() {
        return unitCost;
    }

    public void setUnitCost(BigDecimal unitCost) {
        this.unitCost = unitCost;
    }

    @Override
    public String getStatus() {
        return status;
    }

    @Override
    public void setStatus(String status) {
        this.status = status;
    }
}
