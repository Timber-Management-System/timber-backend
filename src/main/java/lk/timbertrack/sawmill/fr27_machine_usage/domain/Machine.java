package lk.timbertrack.sawmill.fr27_machine_usage.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import lk.timbertrack.core.persistence.BaseEntity;
import lk.timbertrack.core.persistence.HasStatus;

/**
 * Table sawmill.machines (FR-27 Machine usage).
 * Columns match the Flyway migration in src/main/resources/db/migration. Change both together.
 * Base columns (id, version, created_*, updated_*) come from {@link BaseEntity}.
 */
@Entity
@Table(name = "machines", schema = "sawmill")
public class Machine extends BaseEntity implements HasStatus {

    @Column(name = "machine_code", nullable = false)
    private String machineCode;

    @Column(name = "name")
    private String name;

    @Column(name = "type")
    private String type;

    @Column(name = "capacity_m3_hr", precision = 8, scale = 2)
    private BigDecimal capacityM3Hr;

    @Column(name = "hourly_cost", precision = 14, scale = 2)
    private BigDecimal hourlyCost;

    @Column(name = "status", nullable = false)
    private String status = "ACTIVE";

    public String getMachineCode() {
        return machineCode;
    }

    public void setMachineCode(String machineCode) {
        this.machineCode = machineCode;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public BigDecimal getCapacityM3Hr() {
        return capacityM3Hr;
    }

    public void setCapacityM3Hr(BigDecimal capacityM3Hr) {
        this.capacityM3Hr = capacityM3Hr;
    }

    public BigDecimal getHourlyCost() {
        return hourlyCost;
    }

    public void setHourlyCost(BigDecimal hourlyCost) {
        this.hourlyCost = hourlyCost;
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
