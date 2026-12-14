package lk.timbertrack.felling.fr18_equipment_safety.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;
import lk.timbertrack.core.persistence.BaseEntity;

/**
 * Table felling.equipment_usage (FR-18 Equipment, labour and safety).
 * Columns match the Flyway migration in src/main/resources/db/migration. Change both together.
 * Base columns (id, version, created_*, updated_*) come from {@link BaseEntity}.
 */
@Entity
@Table(name = "equipment_usage", schema = "felling")
public class EquipmentUsage extends BaseEntity {

    @Column(name = "work_order_id")
    private Long workOrderId; // FK -> felling.work_orders

    @Column(name = "equipment")
    private String equipment;

    @Column(name = "hours", precision = 6, scale = 2)
    private BigDecimal hours;

    @Column(name = "fuel_litres", precision = 8, scale = 2)
    private BigDecimal fuelLitres;

    @Column(name = "used_on")
    private LocalDate usedOn;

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

    public BigDecimal getHours() {
        return hours;
    }

    public void setHours(BigDecimal hours) {
        this.hours = hours;
    }

    public BigDecimal getFuelLitres() {
        return fuelLitres;
    }

    public void setFuelLitres(BigDecimal fuelLitres) {
        this.fuelLitres = fuelLitres;
    }

    public LocalDate getUsedOn() {
        return usedOn;
    }

    public void setUsedOn(LocalDate usedOn) {
        this.usedOn = usedOn;
    }
}
