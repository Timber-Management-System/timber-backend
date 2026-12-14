package lk.timbertrack.felling.fr15_work_orders.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.Instant;
import lk.timbertrack.core.persistence.BaseEntity;

/**
 * Table felling.work_order_events (FR-15 Work orders).
 * Columns match the Flyway migration in src/main/resources/db/migration. Change both together.
 * Base columns (id, version, created_*, updated_*) come from {@link BaseEntity}.
 */
@Entity
@Table(name = "work_order_events", schema = "felling")
public class WorkOrderEvent extends BaseEntity {

    @Column(name = "work_order_id", nullable = false)
    private Long workOrderId; // FK -> felling.work_orders

    @Column(name = "event")
    private String event;

    @Column(name = "note")
    private String note;

    @Column(name = "by_user")
    private Long byUser;

    @Column(name = "at")
    private Instant at;

    public Long getWorkOrderId() {
        return workOrderId;
    }

    public void setWorkOrderId(Long workOrderId) {
        this.workOrderId = workOrderId;
    }

    public String getEvent() {
        return event;
    }

    public void setEvent(String event) {
        this.event = event;
    }

    public String getNote() {
        return note;
    }

    public void setNote(String note) {
        this.note = note;
    }

    public Long getByUser() {
        return byUser;
    }

    public void setByUser(Long byUser) {
        this.byUser = byUser;
    }

    public Instant getAt() {
        return at;
    }

    public void setAt(Instant at) {
        this.at = at;
    }
}
