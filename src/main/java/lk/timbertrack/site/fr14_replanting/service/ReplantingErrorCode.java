package lk.timbertrack.site.fr14_replanting.service;

import lk.timbertrack.core.error.ErrorCode;

/** FR-14 error codes (the frontend's replanting.error messages). */
public enum ReplantingErrorCode implements ErrorCode {
    /** A cancelled job is not changed any more. */
    CANCELLED(409),
    /** A completed job can't be cancelled. */
    COMPLETED(409),
    UNKNOWN_LOT(422),
    UNKNOWN_SPECIES(422),
    UNKNOWN_TEAM(422),
    UNKNOWN_SUPERVISOR(422),
    /** Dates or counts that don't fit together (details.field names the field). */
    INVALID_INPUT(422),
    /** BR-09: at least 10 characters. */
    REASON_REQUIRED(422);

    private final int httpStatus;

    ReplantingErrorCode(int httpStatus) {
        this.httpStatus = httpStatus;
    }

    @Override
    public int httpStatus() {
        return httpStatus;
    }
}
