package lk.timbertrack.inventory.fr30_stock_by_location.service;

import lk.timbertrack.core.error.ErrorCode;

/** Rules for storage locations (FR-30, maintained from FR-57 master data). */
public enum LocationErrorCode implements ErrorCode {
    DUPLICATE_LOCATION_CODE(409),
    /** Stock on hand or active places inside it: move them first (BR-09 deactivate, never delete). */
    LOCATION_IN_USE(409),
    INVALID_PARENT(422);

    private final int httpStatus;

    LocationErrorCode(int httpStatus) {
        this.httpStatus = httpStatus;
    }

    @Override
    public int httpStatus() {
        return httpStatus;
    }
}
