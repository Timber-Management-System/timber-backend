package lk.timbertrack.sales.fr38_dispatch.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;
import lk.timbertrack.core.persistence.BaseEntity;
import lk.timbertrack.core.persistence.HasStatus;

/**
 * Table sales.dispatches (FR-38 Dispatch).
 * Columns match the Flyway migration in src/main/resources/db/migration. Change both together.
 * Base columns (id, version, created_*, updated_*) come from {@link BaseEntity}.
 */
@Entity
@Table(name = "dispatches", schema = "sales")
public class Dispatch extends BaseEntity implements HasStatus {

    @Column(name = "dispatch_no", nullable = false)
    private String dispatchNo;

    @Column(name = "order_id", nullable = false)
    private Long orderId; // FK -> sales.sales_orders

    @Column(name = "dispatch_date")
    private LocalDate dispatchDate;

    @Column(name = "vehicle_id")
    private Long vehicleId; // FK -> transport.vehicles

    @Column(name = "driver_name")
    private String driverName;

    @Column(name = "status", nullable = false)
    private String status = "SCHEDULED";

    @Column(name = "received_by")
    private String receivedBy;

    @Column(name = "delivered_at")
    private Instant deliveredAt;

    public String getDispatchNo() {
        return dispatchNo;
    }

    public void setDispatchNo(String dispatchNo) {
        this.dispatchNo = dispatchNo;
    }

    public Long getOrderId() {
        return orderId;
    }

    public void setOrderId(Long orderId) {
        this.orderId = orderId;
    }

    public LocalDate getDispatchDate() {
        return dispatchDate;
    }

    public void setDispatchDate(LocalDate dispatchDate) {
        this.dispatchDate = dispatchDate;
    }

    public Long getVehicleId() {
        return vehicleId;
    }

    public void setVehicleId(Long vehicleId) {
        this.vehicleId = vehicleId;
    }

    public String getDriverName() {
        return driverName;
    }

    public void setDriverName(String driverName) {
        this.driverName = driverName;
    }

    @Override
    public String getStatus() {
        return status;
    }

    @Override
    public void setStatus(String status) {
        this.status = status;
    }

    public String getReceivedBy() {
        return receivedBy;
    }

    public void setReceivedBy(String receivedBy) {
        this.receivedBy = receivedBy;
    }

    public Instant getDeliveredAt() {
        return deliveredAt;
    }

    public void setDeliveredAt(Instant deliveredAt) {
        this.deliveredAt = deliveredAt;
    }
}
