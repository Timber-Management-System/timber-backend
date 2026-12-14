package lk.timbertrack.transport.fr23_vehicles_drivers.api.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

/** What the API returns for one transport.vehicles row. Secret columns are never included. */
public record VehicleResponse(
        Long id,
        String regNo,
        String type,
        BigDecimal capacityM3,
        String ownership,
        LocalDate insuranceExpires,
        LocalDate revenueLicExpires,
        String status,
        Long version,
        Instant createdAt,
        Long createdBy,
        Instant updatedAt,
        Long updatedBy) {
}
