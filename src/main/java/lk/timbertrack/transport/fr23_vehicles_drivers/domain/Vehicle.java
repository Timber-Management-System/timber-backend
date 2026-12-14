package lk.timbertrack.transport.fr23_vehicles_drivers.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;
import lk.timbertrack.core.persistence.BaseEntity;
import lk.timbertrack.core.persistence.HasStatus;

/**
 * Table transport.vehicles (FR-23 Vehicles and drivers).
 * Columns match the Flyway migration in src/main/resources/db/migration. Change both together.
 * Base columns (id, version, created_*, updated_*) come from {@link BaseEntity}.
 */
@Entity
@Table(name = "vehicles", schema = "transport")
public class Vehicle extends BaseEntity implements HasStatus {

    @Column(name = "reg_no", nullable = false)
    private String regNo;

    @Column(name = "type")
    private String type;

    @Column(name = "capacity_m3", precision = 12, scale = 3)
    private BigDecimal capacityM3;

    @Column(name = "ownership")
    private String ownership;

    @Column(name = "insurance_expires")
    private LocalDate insuranceExpires;

    @Column(name = "revenue_lic_expires")
    private LocalDate revenueLicExpires;

    @Column(name = "status", nullable = false)
    private String status = "ACTIVE";

    public String getRegNo() {
        return regNo;
    }

    public void setRegNo(String regNo) {
        this.regNo = regNo;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public BigDecimal getCapacityM3() {
        return capacityM3;
    }

    public void setCapacityM3(BigDecimal capacityM3) {
        this.capacityM3 = capacityM3;
    }

    public String getOwnership() {
        return ownership;
    }

    public void setOwnership(String ownership) {
        this.ownership = ownership;
    }

    public LocalDate getInsuranceExpires() {
        return insuranceExpires;
    }

    public void setInsuranceExpires(LocalDate insuranceExpires) {
        this.insuranceExpires = insuranceExpires;
    }

    public LocalDate getRevenueLicExpires() {
        return revenueLicExpires;
    }

    public void setRevenueLicExpires(LocalDate revenueLicExpires) {
        this.revenueLicExpires = revenueLicExpires;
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
