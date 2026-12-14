package lk.timbertrack.transport.fr23_vehicles_drivers.api.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

/** What the API returns for one transport.fuel_logs row. Secret columns are never included. */
public record FuelLogResponse(
        Long id,
        Long vehicleId,
        Long tripId,
        LocalDate filledOn,
        BigDecimal litres,
        BigDecimal costLkr,
        Integer odometerKm,
        Long version,
        Instant createdAt,
        Long createdBy,
        Instant updatedAt,
        Long updatedBy) {
}
