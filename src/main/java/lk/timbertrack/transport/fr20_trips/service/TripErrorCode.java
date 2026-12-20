package lk.timbertrack.transport.fr20_trips.service;

import lk.timbertrack.core.error.ErrorCode;

/** FR-20 error codes. details.field names the form field where there is one. */
public enum TripErrorCode implements ErrorCode {
    TRIP_NOT_FOUND(404),
    VEHICLE_OR_DRIVER_NOT_FOUND(404),
    /** A log is unknown, voided, already moved on or on another open trip (details.logIds). */
    LOG_UNAVAILABLE(409),
    /** BR-04: a dispatch check failed (details.failed: permit, licence, service, logs). */
    DISPATCH_CHECKS_FAILED(409),
    UNKNOWN_SITE(422),
    PERMIT_NOT_FOUND(422),
    INVALID_INPUT(422);

    private final int httpStatus;

    TripErrorCode(int httpStatus) {
        this.httpStatus = httpStatus;
    }

    @Override
    public int httpStatus() {
        return httpStatus;
    }
}
