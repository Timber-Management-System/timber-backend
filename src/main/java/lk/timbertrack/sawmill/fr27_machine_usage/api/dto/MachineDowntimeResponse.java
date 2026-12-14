package lk.timbertrack.sawmill.fr27_machine_usage.api.dto;

import java.time.Instant;

/** What the API returns for one sawmill.machine_downtime row. Secret columns are never included. */
public record MachineDowntimeResponse(
        Long id,
        Long machineId,
        Instant startedAt,
        Instant endedAt,
        String reasonCode,
        String note,
        Long version,
        Instant createdAt,
        Long createdBy,
        Instant updatedAt,
        Long updatedBy) {
}
