package lk.timbertrack.sawmill.fr27_machine_usage.service;

import lk.timbertrack.sawmill.fr27_machine_usage.api.dto.MachineSessionRequest;
import lk.timbertrack.sawmill.fr27_machine_usage.api.dto.MachineSessionResponse;
import lk.timbertrack.sawmill.fr27_machine_usage.domain.MachineSession;

/** Plain Java mapping between MachineSession and its DTOs. Add a field here when you add a column. */
public final class MachineSessionMapper {

    private MachineSessionMapper() {
    }

    public static MachineSessionResponse toResponse(MachineSession e) {
        return new MachineSessionResponse(
                e.getId(),
                e.getMachineId(),
                e.getOrderId(),
                e.getOperatorId(),
                e.getStartedAt(),
                e.getEndedAt(),
                e.getRunHours(),
                e.getVersion(),
                e.getCreatedAt(),
                e.getCreatedBy(),
                e.getUpdatedAt(),
                e.getUpdatedBy());
    }

    /** Copies the non-null request fields onto the entity (create and partial update). */
    public static void apply(MachineSessionRequest r, MachineSession e) {
        if (r.machineId() != null) {
            e.setMachineId(r.machineId());
        }
        if (r.orderId() != null) {
            e.setOrderId(r.orderId());
        }
        if (r.operatorId() != null) {
            e.setOperatorId(r.operatorId());
        }
        if (r.startedAt() != null) {
            e.setStartedAt(r.startedAt());
        }
        if (r.endedAt() != null) {
            e.setEndedAt(r.endedAt());
        }
        if (r.runHours() != null) {
            e.setRunHours(r.runHours());
        }
    }
}
