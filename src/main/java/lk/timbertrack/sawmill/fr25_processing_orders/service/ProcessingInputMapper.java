package lk.timbertrack.sawmill.fr25_processing_orders.service;

import lk.timbertrack.sawmill.fr25_processing_orders.api.dto.ProcessingInputRequest;
import lk.timbertrack.sawmill.fr25_processing_orders.api.dto.ProcessingInputResponse;
import lk.timbertrack.sawmill.fr25_processing_orders.domain.ProcessingInput;

/** Plain Java mapping between ProcessingInput and its DTOs. Add a field here when you add a column. */
public final class ProcessingInputMapper {

    private ProcessingInputMapper() {
    }

    public static ProcessingInputResponse toResponse(ProcessingInput e) {
        return new ProcessingInputResponse(
                e.getId(),
                e.getOrderId(),
                e.getLogId(),
                e.getVolumeM3(),
                e.getIssuedAt(),
                e.isVoided(),
                e.isAllocated(),
                e.getVersion(),
                e.getCreatedAt(),
                e.getCreatedBy(),
                e.getUpdatedAt(),
                e.getUpdatedBy());
    }

    /** Copies the non-null request fields onto the entity (create and partial update). */
    public static void apply(ProcessingInputRequest r, ProcessingInput e) {
        if (r.logId() != null) {
            e.setLogId(r.logId());
        }
        if (r.volumeM3() != null) {
            e.setVolumeM3(r.volumeM3());
        }
    }
}
