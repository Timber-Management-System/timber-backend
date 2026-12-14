package lk.timbertrack.transport.fr21_delivery_notes.api.dto;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;
import lk.timbertrack.core.web.OnCreate;
import lk.timbertrack.core.web.OnUpdate;

/**
 * Body for create (POST) and update (PUT) of transport.delivery_notes.
 * PUT changes only the fields that are not null, and needs the current {@code version} (409 VERSION_CONFLICT if stale).
 * Server-filled fields (status, approvals, totals, note_no, audit columns) are not accepted here.
 */
public record DeliveryNoteRequest(
        @NotNull(groups = OnCreate.class) Long tripId,
        @Size(max = 255) String receivedBy,
        Instant receivedAt,
        @Digits(integer = 9, fraction = 3) @PositiveOrZero BigDecimal receivedM3,
        @PositiveOrZero Integer receivedLogs,
        Long fileId,
        @NotNull(groups = OnUpdate.class) Long version) {
}
