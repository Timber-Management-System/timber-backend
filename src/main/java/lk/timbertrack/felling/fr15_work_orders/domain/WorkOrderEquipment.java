package lk.timbertrack.felling.fr15_work_orders.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lk.timbertrack.core.persistence.BaseEntity;

/**
 * Table felling.work_order_equipment (FR-15 Work orders).
 * Columns match the Flyway migration in src/main/resources/db/migration. Change both together.
 * Base columns (id, version, created_*, updated_*) come from {@link BaseEntity}.
 */
@Entity
@Table(name = "work_order_equipment", schema = "felling")
public class WorkOrderEquipment extends BaseEntity {

    @Column(name = "work_order_id", nullable = false)
    private Long workOrderId; // FK -> felling.work_orders

    @Column(name = "equipment")
    private String equipment;

    @Column(name = "quantity")
    private Integer quantity;

    public Long getWorkOrderId() {
        return workOrderId;
    }

    public void setWorkOrderId(Long workOrderId) {
        this.workOrderId = workOrderId;
    }

    public String getEquipment() {
        return equipment;
    }

    public void setEquipment(String equipment) {
        this.equipment = equipment;
    }

    public Integer getQuantity() {
        return quantity;
    }

    public void setQuantity(Integer quantity) {
        this.quantity = quantity;
    }
}
