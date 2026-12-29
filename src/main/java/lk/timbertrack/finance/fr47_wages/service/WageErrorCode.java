package lk.timbertrack.finance.fr47_wages.service;

import lk.timbertrack.core.error.ErrorCode;

/** FR-47 error codes: the frontend shows them as wages.errors.&lt;code&gt;. */
public enum WageErrorCode implements ErrorCode {
    /** A value is negative, too precise, more than 7 days or 40 overtime hours, or deductions exceed the gross. */
    INVALID_NUMBERS(422),
    /** BR-10: more than 7 days after the week ended. */
    ENTRY_TOO_LATE(422),
    /** The week has not started yet. */
    FUTURE_DATE(422),
    /** The worker already has a record for that week. */
    DUPLICATE(409),
    /** BR-09: a correction needs a reason of 10+ characters. */
    REASON_REQUIRED(422),
    /** BR-07: nobody approves a record they entered or corrected. */
    SELF_APPROVAL(403),
    /** Not allowed in the current state (inactive worker, paid record). */
    WRONG_STATUS(409);

    private final int httpStatus;

    WageErrorCode(int httpStatus) {
        this.httpStatus = httpStatus;
    }

    @Override
    public int httpStatus() {
        return httpStatus;
    }
}
