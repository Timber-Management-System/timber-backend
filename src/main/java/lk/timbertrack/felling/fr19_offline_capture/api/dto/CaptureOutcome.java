package lk.timbertrack.felling.fr19_offline_capture.api.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;

/**
 * The answer for one entry sent from the capture page. Exactly one of these:
 * <ul>
 *   <li>{@code {result: SYNCED, serverRef}}: saved; serverRef is the tree tag or the log id on the server</li>
 *   <li>{@code {result: CONFLICT, conflict}}: the server already has this log or tag with other values; nothing was
 *       overwritten. Someone picks "keep mine" or "keep server" (POST /entries/{clientId}/resolve)</li>
 *   <li>{@code {result: QUOTA_HOLD, quota}}: the log is over the permit's quota left (BR-01) and was not saved; the
 *       compliance officer can be told (POST /entries/{clientId}/notify-compliance)</li>
 * </ul>
 * Other problems (an unknown tree, a closed lot ...) are normal API errors, and the phone tries again later.
 */
public record CaptureOutcome(String result, String serverRef, Conflict conflict, Quota quota) {

    public static final String SYNCED = "SYNCED";
    public static final String CONFLICT = "CONFLICT";
    public static final String QUOTA_HOLD = "QUOTA_HOLD";

    /** The server's copy, shown next to the phone's copy. */
    public record Conflict(Map<String, Object> serverValues, Instant serverSavedAt, String serverSavedBy) {
    }

    /** The log's volume and what the permit had left. */
    public record Quota(String permitRef, BigDecimal entryVolumeM3, BigDecimal quotaLeftM3) {
    }

    public static CaptureOutcome synced(String serverRef) {
        return new CaptureOutcome(SYNCED, serverRef, null, null);
    }

    public static CaptureOutcome conflict(Conflict conflict) {
        return new CaptureOutcome(CONFLICT, null, conflict, null);
    }

    public static CaptureOutcome quotaHold(Quota quota) {
        return new CaptureOutcome(QUOTA_HOLD, null, null, quota);
    }
}
