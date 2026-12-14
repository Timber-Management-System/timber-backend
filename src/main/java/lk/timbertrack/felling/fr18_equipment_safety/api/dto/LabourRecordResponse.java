package lk.timbertrack.felling.fr18_equipment_safety.api.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

/** What the API returns for one felling.labour_records row. Secret columns are never included. */
public record LabourRecordResponse(
        Long id,
        Long workOrderId,
        Long workerId,
        LocalDate workDate,
        BigDecimal hours,
        BigDecimal overtimeHours,
        String task,
        Long version,
        Instant createdAt,
        Long createdBy,
        Instant updatedAt,
        Long updatedBy) {
}
