package lk.timbertrack.felling.fr17_log_tags.service;

import lk.timbertrack.core.error.ErrorCode;

/** FR-17 error codes; the page shows logTags.failure.{code}. */
public enum LogTagErrorCode implements ErrorCode {
    NOT_FOUND(404),
    /** A voided log can't be changed. */
    VOIDED(409),
    /** The felled tree record was voided (FR-16). */
    TREE_VOIDED(409),
    /** The tree's logs are already tagged: correct or void them instead. */
    ALREADY_TAGGED(409),
    /** BR-03: the log would not lead back to a felled tree and its permit. */
    NOT_TRACEABLE(422),
    /** The log has moved on (in transit, received or processed) and can no longer be corrected or voided here. */
    MOVED(409);

    private final int httpStatus;

    LogTagErrorCode(int httpStatus) {
        this.httpStatus = httpStatus;
    }

    @Override
    public int httpStatus() {
        return httpStatus;
    }
}
