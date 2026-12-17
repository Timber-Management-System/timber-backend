package lk.timbertrack.reporting.fr55_export_scheduled.service;

import lk.timbertrack.core.error.ErrorCode;

/** FR-55 errors (the frontend's exports.errors keys). */
public enum ExportErrorCode implements ErrorCode {
    NAME_REQUIRED(422),
    INVALID_TIME(422),
    INVALID_DAY(422),
    INVALID_EMAIL(422),
    RECIPIENT_REQUIRED(422),
    TOO_MANY_RECIPIENTS(422),
    /** Not a report in the catalog, or not a format, frequency or period the schedule supports. */
    INVALID_REPORT(422),
    /** A shared link that has expired or was revoked. */
    LINK_EXPIRED(410);

    private final int httpStatus;

    ExportErrorCode(int httpStatus) {
        this.httpStatus = httpStatus;
    }

    @Override
    public int httpStatus() {
        return httpStatus;
    }
}
