package lk.timbertrack.transport.fr23_vehicles_drivers.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;
import lk.timbertrack.core.persistence.BaseEntity;

/**
 * Table transport.fuel_logs (FR-23 Vehicles and drivers).
 * Columns match the Flyway migration in src/main/resources/db/migration. Change both together.
 * Base columns (id, version, created_*, updated_*) come from {@link BaseEntity}.
 */
@Entity
@Table(name = "fuel_logs", schema = "transport")
public class FuelLog extends BaseEntity {

    @Column(name = "vehicle_id", nullable = false)
    private Long vehicleId; // FK -> transport.vehicles

    @Column(name = "trip_id")
    private Long tripId; // FK -> transport.trips

    @Column(name = "filled_on")
    private LocalDate filledOn;

    @Column(name = "litres", precision = 8, scale = 2)
    private BigDecimal litres;

    @Column(name = "cost_lkr", precision = 14, scale = 2)
    private BigDecimal costLkr;

    @Column(name = "odometer_km")
    private Integer odometerKm;

    public Long getVehicleId() {
        return vehicleId;
    }

    public void setVehicleId(Long vehicleId) {
        this.vehicleId = vehicleId;
    }

    public Long getTripId() {
        return tripId;
    }

    public void setTripId(Long tripId) {
        this.tripId = tripId;
    }

    public LocalDate getFilledOn() {
        return filledOn;
    }

    public void setFilledOn(LocalDate filledOn) {
        this.filledOn = filledOn;
    }

    public BigDecimal getLitres() {
        return litres;
    }

    public void setLitres(BigDecimal litres) {
        this.litres = litres;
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
}
