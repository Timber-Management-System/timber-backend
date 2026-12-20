package lk.timbertrack.transport.fr22_reconciliation.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** The truck reached the sawmill: who received it, the odometer reading (whole km, as typed) and a note. */
public record ArrivalRequest(@NotBlank @Size(max = 120) String sawmillReceiver, @Size(max = 12) String odometerKm,
        @Size(max = 1000) String arrivalNote) {
}
