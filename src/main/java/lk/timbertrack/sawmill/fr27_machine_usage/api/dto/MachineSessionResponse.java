package lk.timbertrack.sawmill.fr27_machine_usage.api.dto;

import java.math.BigDecimal;
import java.time.Instant;

/** What the API returns for one sawmill.machine_sessions row. Secret columns are never included. */
public record MachineSessionResponse(
        Long id,
        Long machineId,
        Long orderId,
        Long operatorId,
        Instant startedAt,
        Instant endedAt,
        BigDecimal runHours,
        Long version,
        Instant createdAt,
        Long createdBy,
        Instant updatedAt,
        Long updatedBy) {
}
