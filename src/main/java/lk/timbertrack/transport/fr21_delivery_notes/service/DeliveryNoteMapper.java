package lk.timbertrack.transport.fr21_delivery_notes.service;

import lk.timbertrack.transport.fr21_delivery_notes.api.dto.DeliveryNoteRequest;
import lk.timbertrack.transport.fr21_delivery_notes.api.dto.DeliveryNoteResponse;
import lk.timbertrack.transport.fr21_delivery_notes.domain.DeliveryNote;

/** Plain Java mapping between DeliveryNote and its DTOs. Add a field here when you add a column. */
public final class DeliveryNoteMapper {

    private DeliveryNoteMapper() {
    }

    public static DeliveryNoteResponse toResponse(DeliveryNote e) {
        return new DeliveryNoteResponse(
                e.getId(),
                e.getNoteNo(),
                e.getTripId(),
                e.getReceivedBy(),
                e.getReceivedAt(),
                e.getReceivedM3(),
                e.getReceivedLogs(),
                e.getFileId(),
                e.getVersion(),
                e.getCreatedAt(),
                e.getCreatedBy(),
                e.getUpdatedAt(),
                e.getUpdatedBy());
    }

    /** Copies the non-null request fields onto the entity (create and partial update). */
    public static void apply(DeliveryNoteRequest r, DeliveryNote e) {
        if (r.tripId() != null) {
            e.setTripId(r.tripId());
        }
        if (r.receivedBy() != null) {
            e.setReceivedBy(r.receivedBy());
        }
        if (r.receivedAt() != null) {
            e.setReceivedAt(r.receivedAt());
        }
        if (r.receivedM3() != null) {
            e.setReceivedM3(r.receivedM3());
        }
        if (r.receivedLogs() != null) {
            e.setReceivedLogs(r.receivedLogs());
        }
        if (r.fileId() != null) {
            e.setFileId(r.fileId());
        }
    }
}
