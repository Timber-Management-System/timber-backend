package lk.timbertrack.licence.fr08_transport_permit.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;
import lk.timbertrack.core.persistence.BaseEntity;
import lk.timbertrack.core.persistence.HasStatus;

/**
 * Table licence.transport_permits (FR-08 Transport permit).
 * Columns match the Flyway migration in src/main/resources/db/migration. Change both together.
 * Base columns (id, version, created_*, updated_*) come from {@link BaseEntity}.
 */
@Entity
@Table(name = "transport_permits", schema = "licence")
public class TransportPermit extends BaseEntity implements HasStatus {

    @Column(name = "permit_no", nullable = false)
    private String permitNo;

    @Column(name = "felling_permit_id", nullable = false)
    private Long fellingPermitId; // FK -> licence.felling_permits

    @Column(name = "vehicle_id")
    private Long vehicleId; // FK -> transport.vehicles

    @Column(name = "valid_from")
    private LocalDate validFrom;

    @Column(name = "valid_to")
    private LocalDate validTo;

    @Column(name = "max_m3", precision = 12, scale = 3)
    private BigDecimal maxM3;

    @Column(name = "max_logs")
    private Integer maxLogs;

    @Column(name = "route")
    private String route;

    @Column(name = "status", nullable = false)
    private String status = "DRAFT";

    public String getPermitNo() {
        return permitNo;
    }

    public void setPermitNo(String permitNo) {
        this.permitNo = permitNo;
    }

    public Long getFellingPermitId() {
        return fellingPermitId;
    }

    public void setFellingPermitId(Long fellingPermitId) {
        this.fellingPermitId = fellingPermitId;
    }

    public Long getVehicleId() {
        return vehicleId;
    }

    public void setVehicleId(Long vehicleId) {
        this.vehicleId = vehicleId;
    }

    public LocalDate getValidFrom() {
        return validFrom;
    }

    public void setValidFrom(LocalDate validFrom) {
        this.validFrom = validFrom;
    }

    public LocalDate getValidTo() {
        return validTo;
    }

    public void setValidTo(LocalDate validTo) {
        this.validTo = validTo;
    }

    public BigDecimal getMaxM3() {
        return maxM3;
    }

    public void setMaxM3(BigDecimal maxM3) {
        this.maxM3 = maxM3;
    }

    public Integer getMaxLogs() {
        return maxLogs;
    }

    public void setMaxLogs(Integer maxLogs) {
        this.maxLogs = maxLogs;
    }

    public String getRoute() {
        return route;
    }

    public void setRoute(String route) {
        this.route = route;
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
