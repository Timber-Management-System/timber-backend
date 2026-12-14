package lk.timbertrack.inventory.fr34_stock_valuation.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;
import lk.timbertrack.core.persistence.BaseEntity;

/**
 * Table inventory.stock_valuation_snapshots (FR-34 Stock valuation).
 * Columns match the Flyway migration in src/main/resources/db/migration. Change both together.
 * Base columns (id, version, created_*, updated_*) come from {@link BaseEntity}.
 */
@Entity
@Table(name = "stock_valuation_snapshots", schema = "inventory")
public class StockValuationSnapshot extends BaseEntity {

    @Column(name = "snapshot_date", nullable = false)
    private LocalDate snapshotDate;

    @Column(name = "item_id", nullable = false)
    private Long itemId; // FK -> inventory.stock_items

    @Column(name = "location_id")
    private Long locationId;

    @Column(name = "quantity_m3", precision = 12, scale = 3)
    private BigDecimal quantityM3;

    @Column(name = "unit_cost", precision = 14, scale = 2)
    private BigDecimal unitCost;

    @Column(name = "value_lkr", precision = 14, scale = 2)
    private BigDecimal valueLkr;

    public LocalDate getSnapshotDate() {
        return snapshotDate;
    }

    public void setSnapshotDate(LocalDate snapshotDate) {
        this.snapshotDate = snapshotDate;
    }

    public Long getItemId() {
        return itemId;
    }

    public void setItemId(Long itemId) {
        this.itemId = itemId;
    }

    public Long getLocationId() {
        return locationId;
    }

    public void setLocationId(Long locationId) {
        this.locationId = locationId;
    }

    public BigDecimal getQuantityM3() {
        return quantityM3;
    }

    public void setQuantityM3(BigDecimal quantityM3) {
        this.quantityM3 = quantityM3;
    }

    public BigDecimal getUnitCost() {
        return unitCost;
    }

    public void setUnitCost(BigDecimal unitCost) {
        this.unitCost = unitCost;
    }

    public BigDecimal getValueLkr() {
        return valueLkr;
    }

    public void setValueLkr(BigDecimal valueLkr) {
        this.valueLkr = valueLkr;
    }
}
