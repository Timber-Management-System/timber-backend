package lk.timbertrack.finance.fr47_wages.api.dto;

import java.math.BigDecimal;
import java.time.Instant;

/** What the API returns for one finance.workers row. Secret columns are never included. */
public record WorkerResponse(
        Long id,
        String workerCode,
        String fullName,
        Long teamId,
        String role,
        String crew,
        String site,
        BigDecimal dailyRate,
        BigDecimal overtimeRate,
        String bankName,
        String status,
        Long version,
        Instant createdAt,
        Long createdBy,
        Instant updatedAt,
        Long updatedBy) {
}
