package lk.timbertrack.felling.fr18_equipment_safety.service;

import lk.timbertrack.felling.fr18_equipment_safety.api.dto.FieldRecordNames;
import lk.timbertrack.felling.fr18_equipment_safety.api.dto.LabourRecordRequest;
import lk.timbertrack.felling.fr18_equipment_safety.api.dto.LabourRecordResponse;
import lk.timbertrack.felling.fr18_equipment_safety.domain.LabourRecord;

/**
 * Plain Java mapping between LabourRecord and its DTOs. Add a field here when you add a column.
 * The worker, shift times, hours and status are set by {@link LabourRecordService}, not here.
 */
public final class LabourRecordMapper {

    private LabourRecordMapper() {
    }

    /** {@code workerCode} and {@code workerName} come from finance.workers when the record has a worker id. */
    public static LabourRecordResponse toResponse(LabourRecord e, FieldRecordNames names, String workerCode, String workerName) {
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
                e.getUpdatedBy(),
                workerCode,
                workerName != null ? workerName : e.getWorkerName(),
                e.getRole(),
                e.getAttendance(),
                FieldRecordLookups.timeOf(e.getStartedAt()),
                FieldRecordLookups.timeOf(e.getEndedAt()),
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
    public static void apply(LabourRecordRequest r, LabourRecord e) {
        if (r.workOrderId() != null) {
            e.setWorkOrderId(r.workOrderId());
        }
        if (r.workerId() != null) {
            e.setWorkerId(r.workerId());
        }
        if (r.workerName() != null) {
            e.setWorkerName(r.workerName().isBlank() ? null : r.workerName().trim());
        }
        if (r.role() != null) {
            e.setRole(r.role());
        }
        if (r.attendance() != null) {
            e.setAttendance(r.attendance());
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
        if (r.notes() != null) {
            e.setNotes(r.notes());
        }
    }
}
