package lk.timbertrack.procurement.fr45_goods_received.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import lk.timbertrack.core.persistence.BaseEntity;

/**
 * Table procurement.goods_received_lines (FR-45 Goods received).
 * Columns match the Flyway migration in src/main/resources/db/migration. Change both together.
 * Base columns (id, version, created_*, updated_*) come from {@link BaseEntity}.
 */
@Entity
@Table(name = "goods_received_lines", schema = "procurement")
public class GoodsReceivedLine extends BaseEntity {

    @Column(name = "grn_id", nullable = false)
    private Long grnId; // FK -> procurement.goods_received

    @Column(name = "po_line_id")
    private Long poLineId; // FK -> procurement.purchase_order_lines

    @Column(name = "qty_received", precision = 12, scale = 3)
    private BigDecimal qtyReceived;

    @Column(name = "qty_rejected", precision = 12, scale = 3)
    private BigDecimal qtyRejected;

    @Column(name = "reject_reason")
    private String rejectReason;

    @Column(name = "location_id")
    private Long locationId; // FK -> inventory.locations

    @Column(name = "movement_id")
    private Long movementId; // FK -> inventory.stock_movements

    public Long getGrnId() {
        return grnId;
    }

    public void setGrnId(Long grnId) {
        this.grnId = grnId;
    }

    public Long getPoLineId() {
        return poLineId;
    }

    public void setPoLineId(Long poLineId) {
        this.poLineId = poLineId;
    }

    public BigDecimal getQtyReceived() {
        return qtyReceived;
    }

    public void setQtyReceived(BigDecimal qtyReceived) {
        this.qtyReceived = qtyReceived;
    }

    public BigDecimal getQtyRejected() {
        return qtyRejected;
    }

    public void setQtyRejected(BigDecimal qtyRejected) {
        this.qtyRejected = qtyRejected;
    }

    public String getRejectReason() {
        return rejectReason;
    }

    public void setRejectReason(String rejectReason) {
        this.rejectReason = rejectReason;
    }

    public Long getLocationId() {
        return locationId;
    }

    public void setLocationId(Long locationId) {
        this.locationId = locationId;
    }

    public Long getMovementId() {
        return movementId;
    }

    public void setMovementId(Long movementId) {
        this.movementId = movementId;
    }
}
