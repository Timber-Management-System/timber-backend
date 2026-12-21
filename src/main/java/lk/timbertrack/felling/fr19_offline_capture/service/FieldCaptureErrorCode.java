package lk.timbertrack.felling.fr19_offline_capture.service;

import lk.timbertrack.core.error.ErrorCode;

/** FR-19 error codes for entries sent one by one from the capture page (details.field where it helps). */
public enum FieldCaptureErrorCode implements ErrorCode {
    /** No tree on the server has this tag yet (a tree surveyed offline must be approved first). */
    UNKNOWN_TREE(422),
    /** The tree is not APPROVED (pending, rejected, or protected: BR-02). */
    TREE_NOT_FELLABLE(422),
    /** The tree's lot has no PLANNED or IN_PROGRESS work order (FR-15), so the felling has nowhere to go. */
    NO_OPEN_WORK_ORDER(422),
    /** The work order has no felling permit, so the quota (BR-01) can't be checked. */
    NO_PERMIT(422),
    /** No log on the server has this log id yet: send its felling log first. */
    UNKNOWN_LOG(422);

    private final int httpStatus;

    FieldCaptureErrorCode(int httpStatus) {
        this.httpStatus = httpStatus;
    }

    @Override
    public int httpStatus() {
        return httpStatus;
    }
}
