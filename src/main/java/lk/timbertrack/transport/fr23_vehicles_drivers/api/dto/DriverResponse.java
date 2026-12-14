package lk.timbertrack.transport.fr23_vehicles_drivers.api.dto;

import java.time.Instant;
import java.time.LocalDate;

/** What the API returns for one transport.drivers row. Secret columns are never included. */
public record DriverResponse(
        Long id,
        String driverCode,
        String fullName,
        String licenceNo,
        LocalDate licenceExpires,
        String phone,
        Long userId,
        String status,
        Long version,
        Instant createdAt,
        Long createdBy,
        Instant updatedAt,
        Long updatedBy) {
}
