package lk.timbertrack.transport.fr23_vehicles_drivers.service;

import lk.timbertrack.transport.fr23_vehicles_drivers.api.dto.FuelLogRequest;
import lk.timbertrack.transport.fr23_vehicles_drivers.api.dto.FuelLogResponse;
import lk.timbertrack.transport.fr23_vehicles_drivers.domain.FuelLog;

/** Plain Java mapping between FuelLog and its DTOs. Add a field here when you add a column. */
public final class FuelLogMapper {

    private FuelLogMapper() {
    }

    public static FuelLogResponse toResponse(FuelLog e) {
        return new FuelLogResponse(
                e.getId(),
                e.getVehicleId(),
                e.getTripId(),
                e.getFilledOn(),
                e.getLitres(),
                e.getCostLkr(),
                e.getOdometerKm(),
                e.getVersion(),
                e.getCreatedAt(),
                e.getCreatedBy(),
                e.getUpdatedAt(),
                e.getUpdatedBy());
    }

    /** Copies the non-null request fields onto the entity (create and partial update). */
    public static void apply(FuelLogRequest r, FuelLog e) {
        if (r.vehicleId() != null) {
            e.setVehicleId(r.vehicleId());
        }
        if (r.tripId() != null) {
            e.setTripId(r.tripId());
        }
        if (r.filledOn() != null) {
            e.setFilledOn(r.filledOn());
        }
        if (r.litres() != null) {
            e.setLitres(r.litres());
        }
        if (r.costLkr() != null) {
            e.setCostLkr(r.costLkr());
        }
        if (r.odometerKm() != null) {
            e.setOdometerKm(r.odometerKm());
        }
    }
}
