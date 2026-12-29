package lk.timbertrack.sawmill.fr24_log_receiving.service;

import lk.timbertrack.sawmill.fr24_log_receiving.api.dto.LogReceiptLineRequest;
import lk.timbertrack.sawmill.fr24_log_receiving.api.dto.LogReceiptLineResponse;
import lk.timbertrack.sawmill.fr24_log_receiving.domain.LogReceiptLine;

/** Plain Java mapping between LogReceiptLine and its DTOs. Add a field here when you add a column. */
public final class LogReceiptLineMapper {

    private LogReceiptLineMapper() {
    }

    public static LogReceiptLineResponse toResponse(LogReceiptLine e) {
        return new LogReceiptLineResponse(
                e.getId(),
                e.getReceiptId(),
                e.getLogId(),
                e.getLengthM(),
                e.getGirthCm(),
                e.getVolumeM3(),
                e.getGrade(),
                e.getCondition(),
                e.isVoided(),
                e.getVoidReason(),
                e.getVersion(),
                e.getCreatedAt(),
                e.getCreatedBy(),
                e.getUpdatedAt(),
                e.getUpdatedBy());
    }

    /** Copies the non-null request fields onto the entity (create and partial update). */
    public static void apply(LogReceiptLineRequest r, LogReceiptLine e) {
        if (r.logId() != null) {
            e.setLogId(r.logId());
        }
        if (r.condition() != null) {
            e.setCondition(r.condition());
        }
    }
}
