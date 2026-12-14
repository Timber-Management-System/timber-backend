package lk.timbertrack.transport.fr23_vehicles_drivers.api.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

/** What the API returns for one transport.maintenance_logs row. Secret columns are never included. */
public record MaintenanceLogResponse(
        Long id,
        Long vehicleId,
        LocalDate serviceDate,
        String type,
        String description,
        BigDecimal costLkr,
        Integer odometerKm,
        LocalDate nextDueOn,
        Long version,
        Instant createdAt,
        Long createdBy,
        Instant updatedAt,
        Long updatedBy) {
}
