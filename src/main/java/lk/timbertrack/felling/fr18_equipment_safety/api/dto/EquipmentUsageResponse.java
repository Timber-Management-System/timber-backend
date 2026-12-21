package lk.timbertrack.felling.fr18_equipment_safety.api.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;

/**
 * What the API returns for one felling.equipment_usage row. Secret columns are never included.
 * The names at the end (work order, site and people) are looked up for the page; the ids stay for clients that use them.
 */
public record EquipmentUsageResponse(
        Long id,
        Long workOrderId,
        String equipment,
        BigDecimal hours,
        BigDecimal fuelLitres,
        LocalDate usedOn,
        Long version,
        Instant createdAt,
        Long createdBy,
        Instant updatedAt,
        Long updatedBy,
        String equipmentType,
        String equipmentCode,
        String operatorName,
        LocalTime startTime,
        LocalTime endTime,
        String condition,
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
