package lk.timbertrack.reporting.fr54_traceability_audit.service;

import lk.timbertrack.core.error.ErrorCode;

/** FR-54 errors (the frontend's traceAudit.errors keys). */
public enum TraceErrorCode implements ErrorCode {
    /** The recipient's name is blank or the email is not an email address. */
    INVALID_RECIPIENT(422),
    /** The last day of access must be after today and at most 30 days ahead. */
    INVALID_EXPIRY(422),
    /** The scope is neither ALL nor an approved felling permit. */
    INVALID_SCOPE(422),
    /** The share was already revoked. */
    ALREADY_REVOKED(409);

    private final int httpStatus;

    TraceErrorCode(int httpStatus) {
        this.httpStatus = httpStatus;
    }

    @Override
    public int httpStatus() {
        return httpStatus;
    }
}
