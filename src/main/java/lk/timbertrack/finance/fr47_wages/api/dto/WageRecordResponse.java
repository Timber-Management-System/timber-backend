package lk.timbertrack.finance.fr47_wages.api.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

/** What the API returns for one finance.wage_records row. Secret columns are never included. */
public record WageRecordResponse(
        Long id,
        Long workerId,
        LocalDate weekStart,
        BigDecimal daysWorked,
        BigDecimal overtimeHours,
        BigDecimal gross,
        BigDecimal deductions,
        BigDecimal net,
        String status,
        Long submittedBy,
        Long approvedBy,
        LocalDate paidOn,
        Long version,
        Instant createdAt,
        Long createdBy,
        Instant updatedAt,
        Long updatedBy) {
}
