package lk.timbertrack.transport.fr23_vehicles_drivers.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;
import lk.timbertrack.core.persistence.BaseEntity;

/**
 * Table transport.maintenance_logs (FR-23 Vehicles and drivers).
 * Columns match the Flyway migration in src/main/resources/db/migration. Change both together.
 * Base columns (id, version, created_*, updated_*) come from {@link BaseEntity}.
 */
@Entity
@Table(name = "maintenance_logs", schema = "transport")
public class MaintenanceLog extends BaseEntity {

    @Column(name = "vehicle_id", nullable = false)
    private Long vehicleId; // FK -> transport.vehicles

    @Column(name = "service_date")
    private LocalDate serviceDate;

    @Column(name = "type")
    private String type;

    @Column(name = "description")
    private String description;

    @Column(name = "cost_lkr", precision = 14, scale = 2)
    private BigDecimal costLkr;

    @Column(name = "odometer_km")
    private Integer odometerKm;

    @Column(name = "next_due_on")
    private LocalDate nextDueOn;

    public Long getVehicleId() {
        return vehicleId;
    }

    public void setVehicleId(Long vehicleId) {
        this.vehicleId = vehicleId;
    }

    public LocalDate getServiceDate() {
        return serviceDate;
    }

    public void setServiceDate(LocalDate serviceDate) {
        this.serviceDate = serviceDate;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public BigDecimal getCostLkr() {
        return costLkr;
    }

    public void setCostLkr(BigDecimal costLkr) {
        this.costLkr = costLkr;
    }

    public Integer getOdometerKm() {
        return odometerKm;
    }

    public void setOdometerKm(Integer odometerKm) {
        this.odometerKm = odometerKm;
    }

    public LocalDate getNextDueOn() {
        return nextDueOn;
    }

    public void setNextDueOn(LocalDate nextDueOn) {
        this.nextDueOn = nextDueOn;
    }
}
