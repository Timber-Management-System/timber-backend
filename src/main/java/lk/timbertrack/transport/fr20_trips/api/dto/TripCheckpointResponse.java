package lk.timbertrack.transport.fr20_trips.api.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/** What the API returns for one transport.trip_checkpoints row. Secret columns are never included. */
public record TripCheckpointResponse(
        Long id,
        Long tripId,
        String checkpoint,
        BigDecimal latitude,
        BigDecimal longitude,
        Instant recordedAt,
        UUID clientUuid,
        Long version,
        Instant createdAt,
        Long createdBy,
        Instant updatedAt,
        Long updatedBy) {
}
