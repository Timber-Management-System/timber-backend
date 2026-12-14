package lk.timbertrack.licence.fr08_transport_permit.service;

import lk.timbertrack.licence.fr08_transport_permit.api.dto.TransportPermitLogRequest;
import lk.timbertrack.licence.fr08_transport_permit.api.dto.TransportPermitLogResponse;
import lk.timbertrack.licence.fr08_transport_permit.domain.TransportPermitLog;

/** Plain Java mapping between TransportPermitLog and its DTOs. Add a field here when you add a column. */
public final class TransportPermitLogMapper {

    private TransportPermitLogMapper() {
    }

    public static TransportPermitLogResponse toResponse(TransportPermitLog e) {
        return new TransportPermitLogResponse(
                e.getId(),
                e.getTransportPermitId(),
                e.getLogId(),
                e.getVolumeM3(),
                e.getVersion(),
                e.getCreatedAt(),
                e.getCreatedBy(),
                e.getUpdatedAt(),
                e.getUpdatedBy());
    }

    /** Copies the non-null request fields onto the entity (create and partial update). */
    public static void apply(TransportPermitLogRequest r, TransportPermitLog e) {
        if (r.logId() != null) {
            e.setLogId(r.logId());
        }
        if (r.volumeM3() != null) {
            e.setVolumeM3(r.volumeM3());
        }
    }
}
