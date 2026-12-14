package lk.timbertrack.felling.fr15_work_orders.api.dto;

import java.time.Instant;

/** What the API returns for one felling.teams row. Secret columns are never included. */
public record TeamResponse(
        Long id,
        String teamCode,
        String name,
        Long leaderUserId,
        Boolean active,
        Long version,
        Instant createdAt,
        Long createdBy,
        Instant updatedAt,
        Long updatedBy) {
}
