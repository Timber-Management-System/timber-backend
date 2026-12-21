package lk.timbertrack.sawmill.fr25_processing_orders.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;
import lk.timbertrack.core.persistence.BaseEntity;
import lk.timbertrack.core.persistence.HasStatus;

/**
 * Table sawmill.processing_orders (FR-25 Processing orders).
 * Columns match the Flyway migration in src/main/resources/db/migration. Change both together.
 * Base columns (id, version, created_*, updated_*) come from {@link BaseEntity}.
 */
@Entity
@Table(name = "processing_orders", schema = "sawmill")
public class ProcessingOrder extends BaseEntity implements HasStatus {

    @Column(name = "order_no", nullable = false)
    private String orderNo;

    @Column(name = "machine_id")
    private Long machineId; // FK -> sawmill.machines

    @Column(name = "species_id")
    private Long speciesId; // FK -> admin.species

    @Column(name = "sales_order_id")
    private Long salesOrderId; // FK -> sales.sales_orders

    @Column(name = "planned_date")
    private LocalDate plannedDate;

    @Column(name = "target_output_m3", precision = 12, scale = 3)
    private BigDecimal targetOutputM3;

    @Column(name = "status", nullable = false)
    private String status = "DRAFT";

    @Column(name = "supervisor_id")
    private Long supervisorId;

    @Column(name = "location_id")
    private Long locationId;

    @Column(name = "operator_id")
    private Long operatorId;

    @Column(name = "draft_step")
    private Short draftStep = 0;

    @Column(name = "cancel_reason")
    private String cancelReason;

    public String getOrderNo() {
        return orderNo;
    }

    public void setOrderNo(String orderNo) {
        this.orderNo = orderNo;
    }

    public Long getMachineId() {
        return machineId;
    }

    public void setMachineId(Long machineId) {
        this.machineId = machineId;
    }

    public Long getSpeciesId() {
        return speciesId;
    }

    public void setSpeciesId(Long speciesId) {
        this.speciesId = speciesId;
    }

    public Long getSalesOrderId() {
        return salesOrderId;
    }

    public void setSalesOrderId(Long salesOrderId) {
        this.salesOrderId = salesOrderId;
    }

    public LocalDate getPlannedDate() {
        return plannedDate;
    }

    public void setPlannedDate(LocalDate plannedDate) {
        this.plannedDate = plannedDate;
    }

    public BigDecimal getTargetOutputM3() {
        return targetOutputM3;
    }

    public void setTargetOutputM3(BigDecimal targetOutputM3) {
        this.targetOutputM3 = targetOutputM3;
    }

    @Override
    public String getStatus() {
        return status;
    }

    @Override
    public void setStatus(String status) {
        this.status = status;
    }

    public Long getSupervisorId() {
        return supervisorId;
    }

    public void setSupervisorId(Long supervisorId) {
        this.supervisorId = supervisorId;
    }

    public Long getLocationId() { return locationId; }
    public void setLocationId(Long locationId) { this.locationId = locationId; }

    public Long getOperatorId() { return operatorId; }
    public void setOperatorId(Long operatorId) { this.operatorId = operatorId; }

    public Short getDraftStep() { return draftStep; }
    public void setDraftStep(Short draftStep) { this.draftStep = draftStep; }

    public String getCancelReason() { return cancelReason; }
    public void setCancelReason(String cancelReason) { this.cancelReason = cancelReason; }

}
