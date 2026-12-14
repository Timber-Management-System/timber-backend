package lk.timbertrack.transport.fr20_trips.service;

import lk.timbertrack.transport.fr20_trips.api.dto.TripCheckpointRequest;
import lk.timbertrack.transport.fr20_trips.api.dto.TripCheckpointResponse;
import lk.timbertrack.transport.fr20_trips.domain.TripCheckpoint;

/** Plain Java mapping between TripCheckpoint and its DTOs. Add a field here when you add a column. */
public final class TripCheckpointMapper {

    private TripCheckpointMapper() {
    }

    public static TripCheckpointResponse toResponse(TripCheckpoint e) {
        return new TripCheckpointResponse(
                e.getId(),
                e.getTripId(),
                e.getCheckpoint(),
                e.getLatitude(),
                e.getLongitude(),
                e.getRecordedAt(),
                e.getClientUuid(),
                e.getVersion(),
                e.getCreatedAt(),
                e.getCreatedBy(),
                e.getUpdatedAt(),
                e.getUpdatedBy());
    }

    /** Copies the non-null request fields onto the entity (create and partial update). */
    public static void apply(TripCheckpointRequest r, TripCheckpoint e) {
        if (r.checkpoint() != null) {
            e.setCheckpoint(r.checkpoint());
        }
        if (r.latitude() != null) {
            e.setLatitude(r.latitude());
        }
        if (r.longitude() != null) {
            e.setLongitude(r.longitude());
        }
        if (r.recordedAt() != null) {
            e.setRecordedAt(r.recordedAt());
        }
        if (r.clientUuid() != null) {
            e.setClientUuid(r.clientUuid());
        }
    }
}
