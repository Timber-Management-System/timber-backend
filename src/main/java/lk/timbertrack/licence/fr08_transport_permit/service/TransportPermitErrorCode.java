package lk.timbertrack.licence.fr08_transport_permit.service;

import lk.timbertrack.core.error.ErrorCode;

/** FR-08 error codes (the frontend's transportPermit messages). */
public enum TransportPermitErrorCode implements ErrorCode {
    PERMIT_ID_EXISTS(409),
    NOT_EDITABLE(409),
    ALREADY_DECIDED(409),
    /** Per trip: one dispatch while ACTIVE. Per consignment: until every scheduled trip has gone. */
    NOT_DISPATCHABLE(409),
    /** BR-09: at least 10 characters. */
    REASON_REQUIRED(422),
    /** BR-03: a log must belong to the parent felling permit, still be at the site and not be on another open permit. */
    LOG_NOT_AVAILABLE(422);

    private final int httpStatus;

    TransportPermitErrorCode(int httpStatus) {
        this.httpStatus = httpStatus;
    }

    @Override
    public int httpStatus() {
        return httpStatus;
    }
}
