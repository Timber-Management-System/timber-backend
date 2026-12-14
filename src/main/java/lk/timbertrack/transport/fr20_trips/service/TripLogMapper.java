package lk.timbertrack.transport.fr20_trips.service;

import lk.timbertrack.transport.fr20_trips.api.dto.TripLogRequest;
import lk.timbertrack.transport.fr20_trips.api.dto.TripLogResponse;
import lk.timbertrack.transport.fr20_trips.domain.TripLog;

/** Plain Java mapping between TripLog and its DTOs. Add a field here when you add a column. */
public final class TripLogMapper {

    private TripLogMapper() {
    }

    public static TripLogResponse toResponse(TripLog e) {
        return new TripLogResponse(
                e.getId(),
                e.getTripId(),
                e.getLogId(),
                e.getVolumeM3(),
                e.getReceived(),
                e.getVersion(),
                e.getCreatedAt(),
                e.getCreatedBy(),
                e.getUpdatedAt(),
                e.getUpdatedBy());
    }

    /** Copies the non-null request fields onto the entity (create and partial update). */
    public static void apply(TripLogRequest r, TripLog e) {
        if (r.logId() != null) {
            e.setLogId(r.logId());
        }
        if (r.volumeM3() != null) {
            e.setVolumeM3(r.volumeM3());
        }
        if (r.received() != null) {
            e.setReceived(r.received());
        }
    }
}
