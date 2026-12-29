package lk.timbertrack.felling.fr19_offline_capture.api.dto;

import java.util.List;
import java.util.UUID;

/** POST /field-capture/sync: one result per entry, in the order they were sent, and the totals. */
public record SyncResponse(int synced, int pending, int failed, int conflicts, int quotaHolds, List<Result> results) {

    /**
     * @param status   SYNCED, PENDING (waiting for its felled tree: send it again later), FAILED, CONFLICT or QUOTA_HOLD
     * @param resultId the id of the felled tree or log created on the server (SYNCED only)
     * @param code     the error code when not SYNCED, as in docs/05-error-codes.md
     * @param replayed true when the entry was already stored and this is the stored result
     */
    public record Result(UUID clientUuid, String entityType, String status, Long resultId, String code, String message, boolean replayed) {
    }
}
