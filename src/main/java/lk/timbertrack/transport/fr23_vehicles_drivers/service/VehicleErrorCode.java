package lk.timbertrack.transport.fr23_vehicles_drivers.service;

import lk.timbertrack.core.error.ErrorCode;

public enum VehicleErrorCode implements ErrorCode {
    DUPLICATE_REG_NO(409);

    private final int httpStatus;

    VehicleErrorCode(int httpStatus) {
        this.httpStatus = httpStatus;
    }

    @Override
    public int httpStatus() {
        return httpStatus;
    }
}
