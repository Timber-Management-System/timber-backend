package lk.timbertrack.felling.fr18_equipment_safety.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.Instant;
import lk.timbertrack.core.persistence.BaseEntity;

/**
 * Table felling.safety_incident_events (FR-18 Equipment, labour and safety).
 * Columns match the Flyway migration in src/main/resources/db/migration. Change both together.
 * Base columns (id, version, created_*, updated_*) come from {@link BaseEntity}.
 */
@Entity
@Table(name = "safety_incident_events", schema = "felling")
public class SafetyIncidentEvent extends BaseEntity {

    @Column(name = "incident_id", nullable = false)
    private Long incidentId; // FK -> felling.safety_incidents

    @Column(name = "action")
    private String action;

    @Column(name = "note")
    private String note;

    @Column(name = "by_user")
    private Long byUser;

    @Column(name = "at")
    private Instant at;

    public Long getIncidentId() {
        return incidentId;
    }

    public void setIncidentId(Long incidentId) {
        this.incidentId = incidentId;
    }

    public String getAction() {
        return action;
    }

    public void setAction(String action) {
        this.action = action;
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
