package lk.timbertrack.licence.fr06_quota_tracking.service;

import lk.timbertrack.core.error.ErrorCode;

/** FR-06 error codes (the frontend's quota.failure.* messages). QUOTA_EXCEEDED and QUOTA_EXHAUSTED send availableM3 and requestedM3 in details. */
public enum QuotaErrorCode implements ErrorCode {
    /** BR-01: more than the quota left. A BLOCKED entry is logged. */
    QUOTA_EXCEEDED(422),
    /** BR-01: nothing left on the permit. A BLOCKED entry is logged. */
    QUOTA_EXHAUSTED(422),
    /** The permit changed while the user was typing (expectedPermitVersion is stale). */
    QUOTA_CHANGED(409),
    PERMIT_NOT_ACTIVE(422),
    /** BR-06: the permit or its licence had expired on the felling date. */
    DOCUMENT_EXPIRED(422),
    INVALID_INPUT(422);

    private final int httpStatus;

    QuotaErrorCode(int httpStatus) {
        this.httpStatus = httpStatus;
    }

    @Override
    public int httpStatus() {
        return httpStatus;
    }
}
