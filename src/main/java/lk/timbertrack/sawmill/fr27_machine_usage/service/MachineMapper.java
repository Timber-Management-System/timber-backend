package lk.timbertrack.sawmill.fr27_machine_usage.service;

import lk.timbertrack.sawmill.fr27_machine_usage.api.dto.MachineRequest;
import lk.timbertrack.sawmill.fr27_machine_usage.api.dto.MachineResponse;
import lk.timbertrack.sawmill.fr27_machine_usage.domain.Machine;

/** Plain Java mapping between Machine and its DTOs. Add a field here when you add a column. */
public final class MachineMapper {

    private MachineMapper() {
    }

    public static MachineResponse toResponse(Machine e) {
        return new MachineResponse(
                e.getId(),
                e.getMachineCode(),
                e.getName(),
                e.getType(),
                e.getCapacityM3Hr(),
                e.getHourlyCost(),
                e.getStatus(),
                e.getVersion(),
                e.getCreatedAt(),
                e.getCreatedBy(),
                e.getUpdatedAt(),
                e.getUpdatedBy());
    }

    /** Copies the non-null request fields onto the entity (create and partial update). */
    public static void apply(MachineRequest r, Machine e) {
        if (r.machineCode() != null) {
            e.setMachineCode(r.machineCode());
        }
        if (r.name() != null) {
            e.setName(r.name());
        }
        if (r.type() != null) {
            e.setType(r.type());
        }
        if (r.capacityM3Hr() != null) {
            e.setCapacityM3Hr(r.capacityM3Hr());
        }
        if (r.hourlyCost() != null) {
            e.setHourlyCost(r.hourlyCost());
        }
    }
}
