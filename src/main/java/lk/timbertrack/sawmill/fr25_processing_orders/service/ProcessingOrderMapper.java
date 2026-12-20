package lk.timbertrack.sawmill.fr25_processing_orders.service;

import lk.timbertrack.sawmill.fr25_processing_orders.api.dto.ProcessingOrderRequest;
import lk.timbertrack.sawmill.fr25_processing_orders.api.dto.ProcessingOrderResponse;
import lk.timbertrack.sawmill.fr25_processing_orders.domain.ProcessingOrder;

/** Plain Java mapping between ProcessingOrder and its DTOs. Add a field here when you add a column. */
public final class ProcessingOrderMapper {

    private ProcessingOrderMapper() {
    }

    public static ProcessingOrderResponse toResponse(ProcessingOrder e) {
        return new ProcessingOrderResponse(
                e.getId(),
                e.getOrderNo(),
                e.getMachineId(),
                e.getSpeciesId(),
                e.getSalesOrderId(),
                e.getPlannedDate(),
                e.getTargetOutputM3(),
                e.getStatus(),
                e.getSupervisorId(),
                e.getLocationId(),
                e.getOperatorId(),
                e.getDraftStep(),
                e.getCancelReason(),
                e.getVersion(),
                e.getCreatedAt(),
                e.getCreatedBy(),
                e.getUpdatedAt(),
                e.getUpdatedBy());
    }

    /** Copies the non-null request fields onto the entity (create and partial update). */
    public static void apply(ProcessingOrderRequest r, ProcessingOrder e) {
        if (r.machineId() != null) {
            e.setMachineId(r.machineId());
        }
        if (r.speciesId() != null) {
            e.setSpeciesId(r.speciesId());
        }
        if (r.salesOrderId() != null) {
            e.setSalesOrderId(r.salesOrderId());
        }
        if (r.plannedDate() != null) {
            e.setPlannedDate(r.plannedDate());
        }
        if (r.targetOutputM3() != null) {
            e.setTargetOutputM3(r.targetOutputM3());
        }
        if (r.supervisorId() != null) {
            e.setSupervisorId(r.supervisorId());
        }
        if (r.locationId() != null) {
            e.setLocationId(r.locationId());
        }
        if (r.operatorId() != null) {
            e.setOperatorId(r.operatorId());
        }
        if (r.draftStep() != null) {
            e.setDraftStep(r.draftStep());
        }
    }
}
