package lk.timbertrack.procurement.fr45_goods_received.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.LocalDate;
import lk.timbertrack.core.persistence.BaseEntity;
import lk.timbertrack.core.persistence.HasStatus;

/**
 * Table procurement.goods_received (FR-45 Goods received).
 * Columns match the Flyway migration in src/main/resources/db/migration. Change both together.
 * Base columns (id, version, created_*, updated_*) come from {@link BaseEntity}.
 */
@Entity
@Table(name = "goods_received", schema = "procurement")
public class GoodsReceived extends BaseEntity implements HasStatus {

    @Column(name = "grn_no", nullable = false)
    private String grnNo;

    @Column(name = "po_id")
    private Long poId; // FK -> procurement.purchase_orders

    @Column(name = "supplier_id")
    private Long supplierId; // FK -> procurement.suppliers

    @Column(name = "received_on")
    private LocalDate receivedOn;

    @Column(name = "received_by")
    private Long receivedBy;

    @Column(name = "status", nullable = false)
    private String status = "DRAFT";

    @Column(name = "delivery_ref")
    private String deliveryRef;

    @Column(name = "notes")
    private String notes;

    public String getGrnNo() {
        return grnNo;
    }

    public void setGrnNo(String grnNo) {
        this.grnNo = grnNo;
    }

    public Long getPoId() {
        return poId;
    }

    public void setPoId(Long poId) {
        this.poId = poId;
    }

    public Long getSupplierId() {
        return supplierId;
    }

    public void setSupplierId(Long supplierId) {
        this.supplierId = supplierId;
    }

    public LocalDate getReceivedOn() {
        return receivedOn;
    }

    public void setReceivedOn(LocalDate receivedOn) {
        this.receivedOn = receivedOn;
    }

    public Long getReceivedBy() {
        return receivedBy;
    }

    public void setReceivedBy(Long receivedBy) {
        this.receivedBy = receivedBy;
    }

    @Override
    public String getStatus() {
        return status;
    }

    @Override
    public void setStatus(String status) {
        this.status = status;
    }

    public String getDeliveryRef() {
        return deliveryRef;
    }

    public void setDeliveryRef(String deliveryRef) {
        this.deliveryRef = deliveryRef;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }
}
