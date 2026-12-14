package lk.timbertrack.felling.fr19_offline_capture.service;

import lk.timbertrack.felling.fr19_offline_capture.api.dto.FieldSyncEntryRequest;
import lk.timbertrack.felling.fr19_offline_capture.api.dto.FieldSyncEntryResponse;
import lk.timbertrack.felling.fr19_offline_capture.domain.FieldSyncEntry;

/** Plain Java mapping between FieldSyncEntry and its DTOs. Add a field here when you add a column. */
public final class FieldSyncEntryMapper {

    private FieldSyncEntryMapper() {
    }

    public static FieldSyncEntryResponse toResponse(FieldSyncEntry e) {
        return new FieldSyncEntryResponse(
                e.getId(),
                e.getClientUuid(),
                e.getDeviceId(),
                e.getUserId(),
                e.getEntityType(),
                e.getPayload(),
                e.getStatus(),
                e.getError(),
                e.getResultId(),
                e.getReceivedAt(),
                e.getVersion(),
                e.getCreatedAt(),
                e.getCreatedBy(),
                e.getUpdatedAt(),
                e.getUpdatedBy());
    }

    /** Copies the non-null request fields onto the entity (create and partial update). */
    public static void apply(FieldSyncEntryRequest r, FieldSyncEntry e) {
        if (r.clientUuid() != null) {
            e.setClientUuid(r.clientUuid());
        }
        if (r.deviceId() != null) {
            e.setDeviceId(r.deviceId());
        }
        if (r.entityType() != null) {
            e.setEntityType(r.entityType());
        }
        if (r.payload() != null) {
            e.setPayload(r.payload());
        }
        if (r.error() != null) {
            e.setError(r.error());
        }
        if (r.resultId() != null) {
            e.setResultId(r.resultId());
        }
    }
}
