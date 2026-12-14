package lk.timbertrack.felling.fr18_equipment_safety.service;

import lk.timbertrack.felling.fr18_equipment_safety.api.dto.EquipmentUsageRequest;
import lk.timbertrack.felling.fr18_equipment_safety.api.dto.EquipmentUsageResponse;
import lk.timbertrack.felling.fr18_equipment_safety.domain.EquipmentUsage;

/** Plain Java mapping between EquipmentUsage and its DTOs. Add a field here when you add a column. */
public final class EquipmentUsageMapper {

    private EquipmentUsageMapper() {
    }

    public static EquipmentUsageResponse toResponse(EquipmentUsage e) {
        return new EquipmentUsageResponse(
                e.getId(),
                e.getWorkOrderId(),
                e.getEquipment(),
                e.getHours(),
                e.getFuelLitres(),
                e.getUsedOn(),
                e.getVersion(),
                e.getCreatedAt(),
                e.getCreatedBy(),
                e.getUpdatedAt(),
                e.getUpdatedBy());
    }

    /** Copies the non-null request fields onto the entity (create and partial update). */
    public static void apply(EquipmentUsageRequest r, EquipmentUsage e) {
        if (r.workOrderId() != null) {
            e.setWorkOrderId(r.workOrderId());
        }
        if (r.equipment() != null) {
            e.setEquipment(r.equipment());
        }
        if (r.hours() != null) {
            e.setHours(r.hours());
        }
        if (r.fuelLitres() != null) {
            e.setFuelLitres(r.fuelLitres());
        }
        if (r.usedOn() != null) {
            e.setUsedOn(r.usedOn());
        }
    }
}
