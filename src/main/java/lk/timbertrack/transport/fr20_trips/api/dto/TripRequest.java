package lk.timbertrack.transport.fr20_trips.api.dto;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;
import lk.timbertrack.core.web.OnCreate;
import lk.timbertrack.core.web.OnUpdate;

/**
 * Body for create (POST) and update (PUT) of transport.trips.
 * PUT changes only the fields that are not null, and needs the current {@code version} (409 VERSION_CONFLICT if stale).
 * Server-filled fields (status, approvals, totals, trip_no, audit columns) are not accepted here.
 */
public record TripRequest(
        Long transportPermitId,
        Long vehicleId,
        Long driverId,
        Long originSiteId,
        @Size(max = 255) String destination,
        Instant plannedDeparture,
        Instant departedAt,
        Instant arrivedAt,
        @Digits(integer = 9, fraction = 3) @PositiveOrZero BigDecimal loadedM3,
        @Digits(integer = 7, fraction = 1) @PositiveOrZero BigDecimal distanceKm,
        @NotNull(groups = OnUpdate.class) Long version) {
}
