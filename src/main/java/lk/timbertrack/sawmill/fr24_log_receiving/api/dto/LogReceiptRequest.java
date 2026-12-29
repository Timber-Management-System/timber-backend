package lk.timbertrack.sawmill.fr24_log_receiving.api.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lk.timbertrack.core.web.OnCreate;
import lk.timbertrack.core.web.OnUpdate;

/**
 * Create a receipt or change its yard before logs are captured.
 * Receipt number, status, counts, volume, receiver and timestamps are managed by the service.
 */
public record LogReceiptRequest(
        @NotNull(groups = OnCreate.class) @Positive(groups = {OnCreate.class, OnUpdate.class}) Long tripId,
        @NotNull(groups = OnCreate.class) @Positive(groups = {OnCreate.class, OnUpdate.class}) Long yardLocationId,
        @NotNull(groups = OnUpdate.class) Long version) {
}
