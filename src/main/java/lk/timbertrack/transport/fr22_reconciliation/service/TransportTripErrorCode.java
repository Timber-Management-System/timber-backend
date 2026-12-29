package lk.timbertrack.transport.fr22_reconciliation.service;

import lk.timbertrack.core.error.ErrorCode;

/** FR-22 arrival and reconciliation error codes. */
public enum TransportTripErrorCode implements ErrorCode {
    TRIP_NOT_FOUND(404),
    CHECKPOINT_NOT_FOUND(404),
    LOG_NOT_ON_TRIP(404),
    /** The trip is not on the road (planned, cancelled or already arrived). */
    NOT_IN_TRANSIT(409),
    /** The trip has not arrived yet, so its logs cannot be scanned in or reconciled. */
    NOT_ARRIVED(409),
    CHECKPOINT_PASSED(409),
    /** The trip was reconciled within tolerance (or its difference approved): nothing more to change. */
    ALREADY_RECONCILED(409),
    INVALID_INPUT(422);

    private final int httpStatus;

    TransportTripErrorCode(int httpStatus) {
        this.httpStatus = httpStatus;
    }

    @Override
    public int httpStatus() {
        return httpStatus;
    }
}
