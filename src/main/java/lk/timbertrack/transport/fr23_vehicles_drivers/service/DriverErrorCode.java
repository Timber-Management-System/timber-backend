package lk.timbertrack.transport.fr23_vehicles_drivers.service;

import lk.timbertrack.core.error.ErrorCode;

public enum DriverErrorCode implements ErrorCode {
    DUPLICATE_DRIVER_CODE(409),
    DUPLICATE_LICENCE_NO(409);

    private final int httpStatus;

    DriverErrorCode(int httpStatus) {
        this.httpStatus = httpStatus;
    }

    @Override
    public int httpStatus() {
        return httpStatus;
    }
}
