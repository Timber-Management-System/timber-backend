package lk.timbertrack.sawmill.fr27_machine_usage.service;

import lk.timbertrack.sawmill.fr27_machine_usage.api.dto.MachineDowntimeRequest;
import lk.timbertrack.sawmill.fr27_machine_usage.api.dto.MachineDowntimeResponse;
import lk.timbertrack.sawmill.fr27_machine_usage.domain.MachineDowntime;

/** Plain Java mapping between MachineDowntime and its DTOs. Add a field here when you add a column. */
public final class MachineDowntimeMapper {

    private MachineDowntimeMapper() {
    }

    public static MachineDowntimeResponse toResponse(MachineDowntime e) {
        return new MachineDowntimeResponse(
                e.getId(),
                e.getMachineId(),
                e.getStartedAt(),
                e.getEndedAt(),
                e.getReasonCode(),
                e.getNote(),
                e.getVersion(),
                e.getCreatedAt(),
                e.getCreatedBy(),
                e.getUpdatedAt(),
                e.getUpdatedBy());
    }

    /** Copies the non-null request fields onto the entity (create and partial update). */
    public static void apply(MachineDowntimeRequest r, MachineDowntime e) {
        if (r.machineId() != null) {
            e.setMachineId(r.machineId());
        }
        if (r.startedAt() != null) {
            e.setStartedAt(r.startedAt());
        }
        if (r.endedAt() != null) {
            e.setEndedAt(r.endedAt());
        }
        if (r.reasonCode() != null) {
            e.setReasonCode(r.reasonCode());
        }
        if (r.note() != null) {
            e.setNote(r.note());
        }
    }
}
