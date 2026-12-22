package lk.timbertrack.licence.fr08_transport_permit.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import lk.timbertrack.core.persistence.BaseEntity;
import lk.timbertrack.core.persistence.HasStatus;

/**
 * Table licence.transport_permits (FR-08 Transport permit).
 * Columns match the Flyway migrations (0903, 1000, 1500) in src/main/resources/db/migration.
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

    @Column(name = "driver_id")
    private Long driverId; // FK -> transport.drivers

    @Column(name = "scope", nullable = false)
    private String scope = "PER_TRIP";

    @Column(name = "consignment_ref")
    private String consignmentRef;

    @Column(name = "delivery_note_ref")
    private String deliveryNoteRef;

    @Column(name = "vehicle_and_route")
    private String vehicleAndRoute;

    @Column(name = "driver_name")
    private String driverName;

    @Column(name = "valid_from")
    private LocalDate validFrom;

    @Column(name = "valid_to")
    private LocalDate validTo;

    @Column(name = "issued_on")
    private LocalDate issuedOn;

    @Column(name = "max_m3", precision = 12, scale = 3)
    private BigDecimal maxM3;

    @Column(name = "volume_m3", precision = 12, scale = 3)
    private BigDecimal volumeM3;

    @Column(name = "max_logs")
    private Integer maxLogs;

    @Column(name = "scheduled_trips", nullable = false)
    private Integer scheduledTrips = 1;

    @Column(name = "completed_trips", nullable = false)
    private Integer completedTrips = 0;

    @Column(name = "route")
    private String route;

    @Column(name = "document_name")
    private String documentName;

    @Column(name = "status", nullable = false)
    private String status = "DRAFT";

    @Column(name = "decision_reason")
    private String decisionReason;

    @Column(name = "approved_by")
    private Long approvedBy; // FK -> auth.users

    @Column(name = "approved_at")
    private Instant approvedAt;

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

    public Long getDriverId() {
        return driverId;
    }

    public void setDriverId(Long driverId) {
        this.driverId = driverId;
    }

    public String getScope() {
        return scope;
    }

    public void setScope(String scope) {
        this.scope = scope;
    }

    public String getConsignmentRef() {
        return consignmentRef;
    }

    public void setConsignmentRef(String consignmentRef) {
        this.consignmentRef = consignmentRef;
    }

    public String getDeliveryNoteRef() {
        return deliveryNoteRef;
    }

    public void setDeliveryNoteRef(String deliveryNoteRef) {
        this.deliveryNoteRef = deliveryNoteRef;
    }

    public String getVehicleAndRoute() {
        return vehicleAndRoute;
    }

    public void setVehicleAndRoute(String vehicleAndRoute) {
        this.vehicleAndRoute = vehicleAndRoute;
    }

    public String getDriverName() {
        return driverName;
    }

    public void setDriverName(String driverName) {
        this.driverName = driverName;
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

    public LocalDate getIssuedOn() {
        return issuedOn;
    }

    public void setIssuedOn(LocalDate issuedOn) {
        this.issuedOn = issuedOn;
    }

    public BigDecimal getMaxM3() {
        return maxM3;
    }

    public void setMaxM3(BigDecimal maxM3) {
        this.maxM3 = maxM3;
    }

    public BigDecimal getVolumeM3() {
        return volumeM3;
    }

    public void setVolumeM3(BigDecimal volumeM3) {
        this.volumeM3 = volumeM3;
    }

    public Integer getMaxLogs() {
        return maxLogs;
    }

    public void setMaxLogs(Integer maxLogs) {
        this.maxLogs = maxLogs;
    }

    public Integer getScheduledTrips() {
        return scheduledTrips;
    }

    public void setScheduledTrips(Integer scheduledTrips) {
        this.scheduledTrips = scheduledTrips;
    }

    public Integer getCompletedTrips() {
        return completedTrips;
    }

    public void setCompletedTrips(Integer completedTrips) {
        this.completedTrips = completedTrips;
    }

    public String getRoute() {
        return route;
    }

    public void setRoute(String route) {
        this.route = route;
    }

    public String getDocumentName() {
        return documentName;
    }

    public void setDocumentName(String documentName) {
        this.documentName = documentName;
    }

    @Override
    public String getStatus() {
        return status;
    }

    @Override
    public void setStatus(String status) {
        this.status = status;
    }

    public String getDecisionReason() {
        return decisionReason;
    }

    public void setDecisionReason(String decisionReason) {
        this.decisionReason = decisionReason;
    }

    public Long getApprovedBy() {
        return approvedBy;
    }

    public void setApprovedBy(Long approvedBy) {
        this.approvedBy = approvedBy;
    }

    public Instant getApprovedAt() {
        return approvedAt;
    }

    public void setApprovedAt(Instant approvedAt) {
        this.approvedAt = approvedAt;
    }
}
