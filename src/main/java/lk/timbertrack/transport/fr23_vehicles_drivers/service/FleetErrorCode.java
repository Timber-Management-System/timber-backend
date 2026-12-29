package lk.timbertrack.transport.fr23_vehicles_drivers.service;

import lk.timbertrack.core.error.ErrorCode;

/** Error codes of the vehicles and drivers page. */
public enum FleetErrorCode implements ErrorCode {
    VEHICLE_NOT_FOUND(404),
    DRIVER_NOT_FOUND(404),
    DUPLICATE_REG_NO(409),
    DUPLICATE_LICENCE_NO(409),
    INVALID_INPUT(422);

    private final int httpStatus;

    FleetErrorCode(int httpStatus) {
        this.httpStatus = httpStatus;
    }

    @Override
    public int httpStatus() {
        return httpStatus;
    }
}
