package lk.timbertrack.transport.fr20_trips.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

/**
 * The create trip form (frontend TripFormInput + dispatch). departure is a local date-time (company time zone), e.g.
 * 2026-12-10T07:00. originSite = a site name, destinationMill = a yard or mill name, permitRef = the transport permit
 * number (needed to dispatch), logIds = log IDs (LOG-...). dispatch = false saves a PLANNED trip; true sends it on its
 * way after the BR-04 checks and makes its delivery note (FR-21).
 */
public record TripInput(
        @NotBlank String vehicleId,
        @NotBlank String driverId,
        @NotBlank String departure,
        @NotBlank @Size(max = 255) String originSite,
        @NotBlank @Size(max = 255) String destinationMill,
        @Size(max = 64) String permitRef,
        @NotNull @Size(max = 500) List<String> logIds,
        boolean dispatch) {
}
