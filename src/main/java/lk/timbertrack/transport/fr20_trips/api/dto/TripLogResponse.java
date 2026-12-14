package lk.timbertrack.transport.fr20_trips.api.dto;

import java.math.BigDecimal;
import java.time.Instant;

/** What the API returns for one transport.trip_logs row. Secret columns are never included. */
public record TripLogResponse(
        Long id,
        Long tripId,
        Long logId,
        BigDecimal volumeM3,
        Boolean received,
        Long version,
        Instant createdAt,
        Long createdBy,
        Instant updatedAt,
        Long updatedBy) {
}
