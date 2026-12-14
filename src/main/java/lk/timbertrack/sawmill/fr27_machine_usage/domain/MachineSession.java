package lk.timbertrack.sawmill.fr27_machine_usage.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import lk.timbertrack.core.persistence.BaseEntity;

/**
 * Table sawmill.machine_sessions (FR-27 Machine usage).
 * Columns match the Flyway migration in src/main/resources/db/migration. Change both together.
 * Base columns (id, version, created_*, updated_*) come from {@link BaseEntity}.
 */
@Entity
@Table(name = "machine_sessions", schema = "sawmill")
public class MachineSession extends BaseEntity {

    @Column(name = "machine_id", nullable = false)
    private Long machineId; // FK -> sawmill.machines

    @Column(name = "order_id")
    private Long orderId; // FK -> sawmill.processing_orders

    @Column(name = "operator_id")
    private Long operatorId;

    @Column(name = "started_at")
    private Instant startedAt;

    @Column(name = "ended_at")
    private Instant endedAt;

    @Column(name = "run_hours", precision = 6, scale = 2)
    private BigDecimal runHours;

    public Long getMachineId() {
        return machineId;
    }

    public void setMachineId(Long machineId) {
        this.machineId = machineId;
    }

    public Long getOrderId() {
        return orderId;
    }

    public void setOrderId(Long orderId) {
        this.orderId = orderId;
    }

    public Long getOperatorId() {
        return operatorId;
    }

    public void setOperatorId(Long operatorId) {
        this.operatorId = operatorId;
    }

    public Instant getStartedAt() {
        return startedAt;
    }

    public void setStartedAt(Instant startedAt) {
        this.startedAt = startedAt;
    }

    public Instant getEndedAt() {
        return endedAt;
    }

    public void setEndedAt(Instant endedAt) {
        this.endedAt = endedAt;
    }

    public BigDecimal getRunHours() {
        return runHours;
    }

    public void setRunHours(BigDecimal runHours) {
        this.runHours = runHours;
    }
}
