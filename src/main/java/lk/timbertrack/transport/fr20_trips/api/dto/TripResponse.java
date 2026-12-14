package lk.timbertrack.transport.fr20_trips.api.dto;

import java.math.BigDecimal;
import java.time.Instant;

/** What the API returns for one transport.trips row. Secret columns are never included. */
public record TripResponse(
        Long id,
        String tripNo,
        Long transportPermitId,
        Long vehicleId,
        Long driverId,
        Long originSiteId,
        String destination,
        Instant plannedDeparture,
        Instant departedAt,
        Instant arrivedAt,
        BigDecimal loadedM3,
        BigDecimal distanceKm,
        String status,
        Long version,
        Instant createdAt,
        Long createdBy,
        Instant updatedAt,
        Long updatedBy) {
}
