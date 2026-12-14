package lk.timbertrack.transport.fr23_vehicles_drivers.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.LocalDate;
import lk.timbertrack.core.persistence.BaseEntity;
import lk.timbertrack.core.persistence.HasStatus;

/**
 * Table transport.drivers (FR-23 Vehicles and drivers).
 * Columns match the Flyway migration in src/main/resources/db/migration. Change both together.
 * Base columns (id, version, created_*, updated_*) come from {@link BaseEntity}.
 */
@Entity
@Table(name = "drivers", schema = "transport")
public class Driver extends BaseEntity implements HasStatus {

    @Column(name = "driver_code", nullable = false)
    private String driverCode;

    @Column(name = "full_name")
    private String fullName;

    @Column(name = "licence_no", nullable = false)
    private String licenceNo;

    @Column(name = "licence_expires")
    private LocalDate licenceExpires;

    @Column(name = "phone")
    private String phone;

    @Column(name = "user_id")
    private Long userId; // FK -> auth.users

    @Column(name = "status", nullable = false)
    private String status = "STANDBY";

    public String getDriverCode() {
        return driverCode;
    }

    public void setDriverCode(String driverCode) {
        this.driverCode = driverCode;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getLicenceNo() {
        return licenceNo;
    }

    public void setLicenceNo(String licenceNo) {
        this.licenceNo = licenceNo;
    }

    public LocalDate getLicenceExpires() {
        return licenceExpires;
    }

    public void setLicenceExpires(LocalDate licenceExpires) {
        this.licenceExpires = licenceExpires;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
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
