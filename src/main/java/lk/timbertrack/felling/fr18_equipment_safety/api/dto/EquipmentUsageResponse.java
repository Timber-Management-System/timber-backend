package lk.timbertrack.felling.fr18_equipment_safety.api.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

/** What the API returns for one felling.equipment_usage row. Secret columns are never included. */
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
        Long updatedBy) {
}
