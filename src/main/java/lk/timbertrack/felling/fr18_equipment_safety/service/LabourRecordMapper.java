package lk.timbertrack.felling.fr18_equipment_safety.service;

import lk.timbertrack.felling.fr18_equipment_safety.api.dto.LabourRecordRequest;
import lk.timbertrack.felling.fr18_equipment_safety.api.dto.LabourRecordResponse;
import lk.timbertrack.felling.fr18_equipment_safety.domain.LabourRecord;

/** Plain Java mapping between LabourRecord and its DTOs. Add a field here when you add a column. */
public final class LabourRecordMapper {

    private LabourRecordMapper() {
    }

    public static LabourRecordResponse toResponse(LabourRecord e) {
        return new LabourRecordResponse(
                e.getId(),
                e.getWorkOrderId(),
                e.getWorkerId(),
                e.getWorkDate(),
                e.getHours(),
                e.getOvertimeHours(),
                e.getTask(),
                e.getVersion(),
                e.getCreatedAt(),
                e.getCreatedBy(),
                e.getUpdatedAt(),
                e.getUpdatedBy());
    }

    /** Copies the non-null request fields onto the entity (create and partial update). */
    public static void apply(LabourRecordRequest r, LabourRecord e) {
        if (r.workOrderId() != null) {
            e.setWorkOrderId(r.workOrderId());
        }
        if (r.workerId() != null) {
            e.setWorkerId(r.workerId());
        }
        if (r.workDate() != null) {
            e.setWorkDate(r.workDate());
        }
        if (r.hours() != null) {
            e.setHours(r.hours());
        }
        if (r.overtimeHours() != null) {
            e.setOvertimeHours(r.overtimeHours());
        }
        if (r.task() != null) {
            e.setTask(r.task());
        }
    }
}
