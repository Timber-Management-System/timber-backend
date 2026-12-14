package lk.timbertrack.transport.fr20_trips.api.dto;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.PositiveOrZero;
import java.math.BigDecimal;
import lk.timbertrack.core.web.OnCreate;

/**
 * Body for adding one transport.trip_logs row under its parent. The parent id comes from the URL.
 */
public record TripLogRequest(
        Long logId,
        @Digits(integer = 9, fraction = 3) @PositiveOrZero BigDecimal volumeM3,
        Boolean received) {
}
