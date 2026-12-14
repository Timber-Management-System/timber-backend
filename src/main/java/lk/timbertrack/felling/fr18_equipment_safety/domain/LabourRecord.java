package lk.timbertrack.felling.fr18_equipment_safety.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;
import lk.timbertrack.core.persistence.BaseEntity;

/**
 * Table felling.labour_records (FR-18 Equipment, labour and safety).
 * Columns match the Flyway migration in src/main/resources/db/migration. Change both together.
 * Base columns (id, version, created_*, updated_*) come from {@link BaseEntity}.
 */
@Entity
@Table(name = "labour_records", schema = "felling")
public class LabourRecord extends BaseEntity {

    @Column(name = "work_order_id")
    private Long workOrderId; // FK -> felling.work_orders

    @Column(name = "worker_id")
    private Long workerId; // FK -> finance.workers

    @Column(name = "work_date")
    private LocalDate workDate;

    @Column(name = "hours", precision = 5, scale = 2)
    private BigDecimal hours;

    @Column(name = "overtime_hours", precision = 5, scale = 2)
    private BigDecimal overtimeHours;

    @Column(name = "task")
    private String task;

    public Long getWorkOrderId() {
        return workOrderId;
    }

    public void setWorkOrderId(Long workOrderId) {
        this.workOrderId = workOrderId;
    }

    public Long getWorkerId() {
        return workerId;
    }

    public void setWorkerId(Long workerId) {
        this.workerId = workerId;
    }

    public LocalDate getWorkDate() {
        return workDate;
    }

    public void setWorkDate(LocalDate workDate) {
        this.workDate = workDate;
    }

    public BigDecimal getHours() {
        return hours;
    }

    public void setHours(BigDecimal hours) {
        this.hours = hours;
    }

    public BigDecimal getOvertimeHours() {
        return overtimeHours;
    }

    public void setOvertimeHours(BigDecimal overtimeHours) {
        this.overtimeHours = overtimeHours;
    }

    public String getTask() {
        return task;
    }

    public void setTask(String task) {
        this.task = task;
    }
}
