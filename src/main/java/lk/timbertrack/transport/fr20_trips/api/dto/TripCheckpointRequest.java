package lk.timbertrack.transport.fr20_trips.api.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import lk.timbertrack.core.web.OnCreate;

/**
 * Body for adding one transport.trip_checkpoints row under its parent. The parent id comes from the URL.
 */
public record TripCheckpointRequest(
        @Size(max = 255) String checkpoint,
        @Digits(integer = 3, fraction = 6) @DecimalMin("-90") @DecimalMax("90") BigDecimal latitude,
        @Digits(integer = 3, fraction = 6) @DecimalMin("-180") @DecimalMax("180") BigDecimal longitude,
        Instant recordedAt,
        UUID clientUuid) {
}
