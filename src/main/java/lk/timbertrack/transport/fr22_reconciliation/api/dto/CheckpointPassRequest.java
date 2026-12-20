package lk.timbertrack.transport.fr22_reconciliation.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** The officer who cleared the truck at a checkpoint, with optional GPS and a note. */
public record CheckpointPassRequest(@NotBlank @Size(max = 120) String officerName, @Size(max = 120) String gpsCoords,
        @Size(max = 1000) String note) {
}
