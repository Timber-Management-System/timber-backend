package lk.timbertrack.finance.fr47_wages.service;

import lk.timbertrack.finance.fr47_wages.api.dto.WorkerRequest;
import lk.timbertrack.finance.fr47_wages.api.dto.WorkerResponse;
import lk.timbertrack.finance.fr47_wages.domain.Worker;

/** Plain Java mapping between Worker and its DTOs. Add a field here when you add a column. */
public final class WorkerMapper {

    private WorkerMapper() {
    }

    public static WorkerResponse toResponse(Worker e) {
        return new WorkerResponse(
                e.getId(),
                e.getWorkerCode(),
                e.getFullName(),
                e.getTeamId(),
                e.getRole(),
                e.getCrew(),
                e.getSite(),
                e.getDailyRate(),
                e.getOvertimeRate(),
                e.getBankName(),
                e.getStatus(),
                e.getVersion(),
                e.getCreatedAt(),
                e.getCreatedBy(),
                e.getUpdatedAt(),
                e.getUpdatedBy());
    }

    /** Copies the non-null request fields onto the entity (create and partial update). */
    public static void apply(WorkerRequest r, Worker e) {
        if (r.workerCode() != null) {
            e.setWorkerCode(r.workerCode());
        }
        if (r.fullName() != null) {
            e.setFullName(r.fullName());
        }
        if (r.teamId() != null) {
            e.setTeamId(r.teamId());
        }
        if (r.role() != null) {
            e.setRole(r.role());
        }
        if (r.crew() != null) {
            e.setCrew(r.crew());
        }
        if (r.site() != null) {
            e.setSite(r.site());
        }
        if (r.dailyRate() != null) {
            e.setDailyRate(r.dailyRate());
        }
        if (r.overtimeRate() != null) {
            e.setOvertimeRate(r.overtimeRate());
        }
        if (r.bankName() != null) {
            e.setBankName(r.bankName());
        }
    }
}
