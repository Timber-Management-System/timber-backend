package lk.timbertrack.felling.fr18_equipment_safety.service;

import lk.timbertrack.felling.fr18_equipment_safety.api.dto.EquipmentUsageRequest;
import lk.timbertrack.felling.fr18_equipment_safety.api.dto.EquipmentUsageResponse;
import lk.timbertrack.felling.fr18_equipment_safety.api.dto.FieldRecordNames;
import lk.timbertrack.felling.fr18_equipment_safety.domain.EquipmentUsage;

/**
 * Plain Java mapping between EquipmentUsage and its DTOs. Add a field here when you add a column.
 * The shift times, hours and status are set by {@link EquipmentUsageService}, not here.
 */
public final class EquipmentUsageMapper {

    private EquipmentUsageMapper() {
    }

    public static EquipmentUsageResponse toResponse(EquipmentUsage e, FieldRecordNames names) {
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
                e.getUpdatedBy(),
                e.getEquipmentType(),
                e.getEquipmentCode(),
                e.getOperatorName(),
                FieldRecordLookups.timeOf(e.getStartedAt()),
                FieldRecordLookups.timeOf(e.getEndedAt()),
                e.getCondition(),
                e.getNotes(),
                e.getStatus(),
                e.getSubmittedAt(),
                e.getReturnNote(),
                e.getVoidReason(),
                e.getEditedBy(),
                e.getApprovedBy(),
                e.getApprovedAt(),
                e.getVoidedBy(),
                names);
    }

    /** Copies the non-null request fields onto the entity (create and partial update). */
    public static void apply(EquipmentUsageRequest r, EquipmentUsage e) {
        if (r.workOrderId() != null) {
            e.setWorkOrderId(r.workOrderId());
        }
        if (r.equipment() != null) {
            e.setEquipment(r.equipment());
        }
        if (r.equipmentType() != null) {
            e.setEquipmentType(r.equipmentType());
        }
        if (r.equipmentCode() != null) {
            e.setEquipmentCode(r.equipmentCode().trim());
        }
        if (r.operatorName() != null) {
            e.setOperatorName(r.operatorName().trim());
        }
        if (r.hours() != null) {
            e.setHours(r.hours());
        }
        if (r.fuelLitres() != null) {
            e.setFuelLitres(r.fuelLitres());
        }
        if (r.condition() != null) {
            e.setCondition(r.condition());
        }
        if (r.notes() != null) {
            e.setNotes(r.notes());
        }
        if (r.usedOn() != null) {
            e.setUsedOn(r.usedOn());
        }
    }
}
