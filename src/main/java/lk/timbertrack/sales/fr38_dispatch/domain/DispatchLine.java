package lk.timbertrack.sales.fr38_dispatch.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import lk.timbertrack.core.persistence.BaseEntity;

/**
 * Table sales.dispatch_lines (FR-38 Dispatch).
 * Columns match the Flyway migration in src/main/resources/db/migration. Change both together.
 * Base columns (id, version, created_*, updated_*) come from {@link BaseEntity}.
 */
@Entity
@Table(name = "dispatch_lines", schema = "sales")
public class DispatchLine extends BaseEntity {

    @Column(name = "dispatch_id", nullable = false)
    private Long dispatchId; // FK -> sales.dispatches

    @Column(name = "order_line_id")
    private Long orderLineId; // FK -> sales.sales_order_lines

    @Column(name = "stock_item_id")
    private Long stockItemId; // FK -> inventory.stock_items

    @Column(name = "quantity_m3", precision = 12, scale = 3)
    private BigDecimal quantityM3;

    @Column(name = "movement_id")
    private Long movementId; // FK -> inventory.stock_movements

    public Long getDispatchId() {
        return dispatchId;
    }

    public void setDispatchId(Long dispatchId) {
        this.dispatchId = dispatchId;
    }

    public Long getOrderLineId() {
        return orderLineId;
    }

    public void setOrderLineId(Long orderLineId) {
        this.orderLineId = orderLineId;
    }

    public Long getStockItemId() {
        return stockItemId;
    }

    public void setStockItemId(Long stockItemId) {
        this.stockItemId = stockItemId;
    }

    public BigDecimal getQuantityM3() {
        return quantityM3;
    }

    public void setQuantityM3(BigDecimal quantityM3) {
        this.quantityM3 = quantityM3;
    }

    public Long getMovementId() {
        return movementId;
    }

    public void setMovementId(Long movementId) {
        this.movementId = movementId;
    }
}
