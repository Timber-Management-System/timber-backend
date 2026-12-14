package lk.timbertrack.finance.fr47_wages.service;

import lk.timbertrack.finance.fr47_wages.api.dto.WageRecordRequest;
import lk.timbertrack.finance.fr47_wages.api.dto.WageRecordResponse;
import lk.timbertrack.finance.fr47_wages.domain.WageRecord;

/** Plain Java mapping between WageRecord and its DTOs. Add a field here when you add a column. */
public final class WageRecordMapper {

    private WageRecordMapper() {
    }

    public static WageRecordResponse toResponse(WageRecord e) {
        return new WageRecordResponse(
                e.getId(),
                e.getWorkerId(),
                e.getWeekStart(),
                e.getDaysWorked(),
                e.getOvertimeHours(),
                e.getGross(),
                e.getDeductions(),
                e.getNet(),
                e.getStatus(),
                e.getSubmittedBy(),
                e.getApprovedBy(),
                e.getPaidOn(),
                e.getVersion(),
                e.getCreatedAt(),
                e.getCreatedBy(),
                e.getUpdatedAt(),
                e.getUpdatedBy());
    }

    /** Copies the non-null request fields onto the entity (create and partial update). */
    public static void apply(WageRecordRequest r, WageRecord e) {
        if (r.workerId() != null) {
            e.setWorkerId(r.workerId());
        }
        if (r.weekStart() != null) {
            e.setWeekStart(r.weekStart());
        }
        if (r.daysWorked() != null) {
            e.setDaysWorked(r.daysWorked());
        }
        if (r.overtimeHours() != null) {
            e.setOvertimeHours(r.overtimeHours());
        }
        if (r.gross() != null) {
            e.setGross(r.gross());
        }
        if (r.deductions() != null) {
            e.setDeductions(r.deductions());
        }
        if (r.net() != null) {
            e.setNet(r.net());
        }
        if (r.paidOn() != null) {
            e.setPaidOn(r.paidOn());
        }
    }
}
