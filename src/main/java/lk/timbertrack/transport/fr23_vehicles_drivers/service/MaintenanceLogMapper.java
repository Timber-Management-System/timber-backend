package lk.timbertrack.transport.fr23_vehicles_drivers.service;

import lk.timbertrack.transport.fr23_vehicles_drivers.api.dto.MaintenanceLogRequest;
import lk.timbertrack.transport.fr23_vehicles_drivers.api.dto.MaintenanceLogResponse;
import lk.timbertrack.transport.fr23_vehicles_drivers.domain.MaintenanceLog;

/** Plain Java mapping between MaintenanceLog and its DTOs. Add a field here when you add a column. */
public final class MaintenanceLogMapper {

    private MaintenanceLogMapper() {
    }

    public static MaintenanceLogResponse toResponse(MaintenanceLog e) {
        return new MaintenanceLogResponse(
                e.getId(),
                e.getVehicleId(),
                e.getServiceDate(),
                e.getType(),
                e.getDescription(),
                e.getCostLkr(),
                e.getOdometerKm(),
                e.getNextDueOn(),
                e.getVersion(),
                e.getCreatedAt(),
                e.getCreatedBy(),
                e.getUpdatedAt(),
                e.getUpdatedBy());
    }

    /** Copies the non-null request fields onto the entity (create and partial update). */
    public static void apply(MaintenanceLogRequest r, MaintenanceLog e) {
        if (r.vehicleId() != null) {
            e.setVehicleId(r.vehicleId());
        }
        if (r.serviceDate() != null) {
            e.setServiceDate(r.serviceDate());
        }
        if (r.type() != null) {
            e.setType(r.type());
        }
        if (r.description() != null) {
            e.setDescription(r.description());
        }
        if (r.costLkr() != null) {
            e.setCostLkr(r.costLkr());
        }
        if (r.odometerKm() != null) {
            e.setOdometerKm(r.odometerKm());
        }
        if (r.nextDueOn() != null) {
            e.setNextDueOn(r.nextDueOn());
        }
    }
}
