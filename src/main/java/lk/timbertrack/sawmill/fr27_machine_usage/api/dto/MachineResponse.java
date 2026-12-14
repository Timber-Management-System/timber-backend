package lk.timbertrack.sawmill.fr27_machine_usage.api.dto;

import java.math.BigDecimal;
import java.time.Instant;

/** What the API returns for one sawmill.machines row. Secret columns are never included. */
public record MachineResponse(
        Long id,
        String machineCode,
        String name,
        String type,
        BigDecimal capacityM3Hr,
        BigDecimal hourlyCost,
        String status,
        Long version,
        Instant createdAt,
        Long createdBy,
        Instant updatedAt,
        Long updatedBy) {
}
