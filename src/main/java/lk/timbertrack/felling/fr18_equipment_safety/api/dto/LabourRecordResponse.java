package lk.timbertrack.felling.fr18_equipment_safety.api.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;

/**
 * What the API returns for one felling.labour_records row. Secret columns are never included.
 * {@code workerName} is the worker's name from finance.workers, or the name typed for a casual worker.
 */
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
        Long updatedBy,
        String workerCode,
        String workerName,
        String role,
        String attendance,
        LocalTime startTime,
        LocalTime endTime,
        String notes,
        String status,
        Instant submittedAt,
        String returnNote,
        String voidReason,
        Long editedBy,
        Long approvedBy,
        Instant approvedAt,
        Long voidedBy,
        FieldRecordNames names) {
}
