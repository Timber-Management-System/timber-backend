package lk.timbertrack.felling.fr18_equipment_safety.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.Instant;
import lk.timbertrack.core.persistence.BaseEntity;
import lk.timbertrack.core.persistence.HasStatus;

/**
 * Table felling.safety_incidents (FR-18 Equipment, labour and safety).
 * Columns match the Flyway migration in src/main/resources/db/migration. Change both together.
 * Base columns (id, version, created_*, updated_*) come from {@link BaseEntity}.
 */
@Entity
@Table(name = "safety_incidents", schema = "felling")
public class SafetyIncident extends BaseEntity implements HasStatus {

    @Column(name = "location")
    private String location;

    @Column(name = "people_involved")
    private String peopleInvolved;

    @Column(name = "equipment_involved")
    private String equipmentInvolved;

    @Column(name = "immediate_action")
    private String immediateAction;

    @Column(name = "incident_no", nullable = false)
    private String incidentNo;

    @Column(name = "work_order_id")
    private Long workOrderId; // FK -> felling.work_orders

    @Column(name = "occurred_at")
    private Instant occurredAt;

    @Column(name = "type")
    private String type;

    @Column(name = "severity")
    private String severity;

    @Column(name = "description")
    private String description;

    @Column(name = "injured_count")
    private Integer injuredCount;

    @Column(name = "status", nullable = false)
    private String status = "REPORTED";

    @Column(name = "reported_by")
    private Long reportedBy;

    public String getIncidentNo() {
        return incidentNo;
    }

    public void setIncidentNo(String incidentNo) {
        this.incidentNo = incidentNo;
    }

    public Long getWorkOrderId() {
        return workOrderId;
    }

    public void setWorkOrderId(Long workOrderId) {
        this.workOrderId = workOrderId;
    }

    public Instant getOccurredAt() {
        return occurredAt;
    }

    public void setOccurredAt(Instant occurredAt) {
        this.occurredAt = occurredAt;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public String getSeverity() {
        return severity;
    }

    public void setSeverity(String severity) {
        this.severity = severity;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public Integer getInjuredCount() {
        return injuredCount;
    }

    public void setInjuredCount(Integer injuredCount) {
        this.injuredCount = injuredCount;
    }

    @Override
    public String getStatus() {
        return status;
    }

    @Override
    public void setStatus(String status) {
        this.status = status;
    }

    public Long getReportedBy() {
        return reportedBy;
    }

    public void setReportedBy(Long reportedBy) {
        this.reportedBy = reportedBy;
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public String getPeopleInvolved() {
        return peopleInvolved;
    }

    public void setPeopleInvolved(String peopleInvolved) {
        this.peopleInvolved = peopleInvolved;
    }

    public String getEquipmentInvolved() {
        return equipmentInvolved;
    }

    public void setEquipmentInvolved(String equipmentInvolved) {
        this.equipmentInvolved = equipmentInvolved;
    }

    public String getImmediateAction() {
        return immediateAction;
    }

    public void setImmediateAction(String immediateAction) {
        this.immediateAction = immediateAction;
    }
}
