package lk.timbertrack.transport.fr20_trips.service;

import lk.timbertrack.transport.fr20_trips.api.dto.TripRequest;
import lk.timbertrack.transport.fr20_trips.api.dto.TripResponse;
import lk.timbertrack.transport.fr20_trips.domain.Trip;

/** Plain Java mapping between Trip and its DTOs. Add a field here when you add a column. */
public final class TripMapper {

    private TripMapper() {
    }

    public static TripResponse toResponse(Trip e) {
        return new TripResponse(
                e.getId(),
                e.getTripNo(),
                e.getTransportPermitId(),
                e.getVehicleId(),
                e.getDriverId(),
                e.getOriginSiteId(),
                e.getDestination(),
                e.getPlannedDeparture(),
                e.getDepartedAt(),
                e.getArrivedAt(),
                e.getLoadedM3(),
                e.getDistanceKm(),
                e.getStatus(),
                e.getVersion(),
                e.getCreatedAt(),
                e.getCreatedBy(),
                e.getUpdatedAt(),
                e.getUpdatedBy());
    }

    /** Copies the non-null request fields onto the entity (create and partial update). */
    public static void apply(TripRequest r, Trip e) {
        if (r.transportPermitId() != null) {
            e.setTransportPermitId(r.transportPermitId());
        }
        if (r.vehicleId() != null) {
            e.setVehicleId(r.vehicleId());
        }
        if (r.driverId() != null) {
            e.setDriverId(r.driverId());
        }
        if (r.originSiteId() != null) {
            e.setOriginSiteId(r.originSiteId());
        }
        if (r.destination() != null) {
            e.setDestination(r.destination());
        }
        if (r.plannedDeparture() != null) {
            e.setPlannedDeparture(r.plannedDeparture());
        }
        if (r.departedAt() != null) {
            e.setDepartedAt(r.departedAt());
        }
        if (r.arrivedAt() != null) {
            e.setArrivedAt(r.arrivedAt());
        }
        if (r.loadedM3() != null) {
            e.setLoadedM3(r.loadedM3());
        }
        if (r.distanceKm() != null) {
            e.setDistanceKm(r.distanceKm());
        }
    }
}
