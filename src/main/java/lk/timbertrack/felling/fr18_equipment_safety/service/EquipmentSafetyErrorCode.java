package lk.timbertrack.felling.fr18_equipment_safety.service;

import lk.timbertrack.core.error.ErrorCode;

/** FR-18 error codes. details.field names the form field where there is one. */
public enum EquipmentSafetyErrorCode implements ErrorCode {
    /** The work order id does not exist. */
    UNKNOWN_WORK_ORDER(422),
    /** A completed or cancelled work order takes no new or changed labour / equipment records. */
    WORK_ORDER_CLOSED(409),
    /** Hours, dates or other values that don't fit (details.field). */
    INVALID_INPUT(422),
    /** No worker has the employee number given as workerCode. */
    UNKNOWN_WORKER(422);

    private final int httpStatus;

    EquipmentSafetyErrorCode(int httpStatus) {
        this.httpStatus = httpStatus;
    }

    @Override
    public int httpStatus() {
        return httpStatus;
    }
}
