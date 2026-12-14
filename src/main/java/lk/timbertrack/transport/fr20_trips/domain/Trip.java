package lk.timbertrack.transport.fr20_trips.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import lk.timbertrack.core.persistence.BaseEntity;
import lk.timbertrack.core.persistence.HasStatus;

/**
 * Table transport.trips (FR-20 Trips).
 * Columns match the Flyway migration in src/main/resources/db/migration. Change both together.
 * Base columns (id, version, created_*, updated_*) come from {@link BaseEntity}.
 */
@Entity
@Table(name = "trips", schema = "transport")
public class Trip extends BaseEntity implements HasStatus {

    @Column(name = "trip_no", nullable = false)
    private String tripNo;

    @Column(name = "transport_permit_id")
    private Long transportPermitId; // FK -> licence.transport_permits

    @Column(name = "vehicle_id")
    private Long vehicleId; // FK -> transport.vehicles

    @Column(name = "driver_id")
    private Long driverId; // FK -> transport.drivers

    @Column(name = "origin_site_id")
    private Long originSiteId; // FK -> site.sites

    @Column(name = "destination")
    private String destination;

    @Column(name = "planned_departure")
    private Instant plannedDeparture;

    @Column(name = "departed_at")
    private Instant departedAt;

    @Column(name = "arrived_at")
    private Instant arrivedAt;

    @Column(name = "loaded_m3", precision = 12, scale = 3)
    private BigDecimal loadedM3;

    @Column(name = "distance_km", precision = 8, scale = 1)
    private BigDecimal distanceKm;

    @Column(name = "status", nullable = false)
    private String status = "PLANNED";

    public String getTripNo() {
        return tripNo;
    }

    public void setTripNo(String tripNo) {
        this.tripNo = tripNo;
    }

    public Long getTransportPermitId() {
        return transportPermitId;
    }

    public void setTransportPermitId(Long transportPermitId) {
        this.transportPermitId = transportPermitId;
    }

    public Long getVehicleId() {
        return vehicleId;
    }

    public void setVehicleId(Long vehicleId) {
        this.vehicleId = vehicleId;
    }

    public Long getDriverId() {
        return driverId;
    }

    public void setDriverId(Long driverId) {
        this.driverId = driverId;
    }

    public Long getOriginSiteId() {
        return originSiteId;
    }

    public void setOriginSiteId(Long originSiteId) {
        this.originSiteId = originSiteId;
    }

    public String getDestination() {
        return destination;
    }

    public void setDestination(String destination) {
        this.destination = destination;
    }

    public Instant getPlannedDeparture() {
        return plannedDeparture;
    }

    public void setPlannedDeparture(Instant plannedDeparture) {
        this.plannedDeparture = plannedDeparture;
    }

    public Instant getDepartedAt() {
        return departedAt;
    }

    public void setDepartedAt(Instant departedAt) {
        this.departedAt = departedAt;
    }

    public Instant getArrivedAt() {
        return arrivedAt;
    }

    public void setArrivedAt(Instant arrivedAt) {
        this.arrivedAt = arrivedAt;
    }

    public BigDecimal getLoadedM3() {
        return loadedM3;
    }

    public void setLoadedM3(BigDecimal loadedM3) {
        this.loadedM3 = loadedM3;
    }

    public BigDecimal getDistanceKm() {
        return distanceKm;
    }

    public void setDistanceKm(BigDecimal distanceKm) {
        this.distanceKm = distanceKm;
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
