package lk.timbertrack.felling.fr15_work_orders.service;

import lk.timbertrack.core.error.ErrorCode;

/** FR-15 error codes (the frontend's workOrders.error messages). details.field names the form field where there is one. */
public enum WorkOrderErrorCode implements ErrorCode {
    UNKNOWN_LOT(422),
    LOT_CLOSED(409),
    /** The lot has no felling permit linked (FR-05 / FR-10). */
    NO_PERMIT(422),
    /** The lot can't be changed once felling has started. */
    LOT_LOCKED(409),
    UNKNOWN_TEAM(422),
    UNKNOWN_COORDINATOR(422),
    /** Dates, counts or equipment that don't fit (details.field). */
    INVALID_INPUT(422),
    /** A completed or cancelled order is not changed any more. */
    CLOSED(409),
    /** Start, complete or cancel from a status that does not allow it. */
    BAD_STATUS(409),
    /** BR-09: at least 10 characters. */
    REASON_REQUIRED(422),
    DUPLICATE_TEAM(409),
    /** A team with open work orders can't be made inactive. */
    TEAM_IN_USE(409),
    TREE_NOT_FOUND(422),
    TREE_NOT_ON_LOT(422),
    TREE_NOT_APPROVED(422),
    /** The tree is already on an open work order. */
    TREE_ASSIGNED(409),
    /** The order already has as many trees as its target. */
    TARGET_REACHED(409);

    private final int httpStatus;

    WorkOrderErrorCode(int httpStatus) {
        this.httpStatus = httpStatus;
    }

    @Override
    public int httpStatus() {
        return httpStatus;
    }
}
