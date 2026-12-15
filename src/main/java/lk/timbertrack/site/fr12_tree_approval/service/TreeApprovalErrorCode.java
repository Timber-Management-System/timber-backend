package lk.timbertrack.site.fr12_tree_approval.service;

import lk.timbertrack.core.error.ErrorCode;

/** FR-12 error codes (the frontend's treeApproval.errors messages). */
public enum TreeApprovalErrorCode implements ErrorCode {
    /** Only a PENDING tree can be approved or rejected. */
    NOT_PENDING(409),
    /** Only an APPROVED (not felled) or REJECTED tree can be re-opened. */
    NOT_DECIDED(409),
    /** One or more approval checks failed; details.failed lists them (notProtected, validPermit, speciesOnPermit, quotaEnough, surveyComplete, photoGps). */
    APPROVAL_CHECKS_FAILED(422),
    /** BR-09: at least 10 characters. */
    REASON_REQUIRED(422);

    private final int httpStatus;

    TreeApprovalErrorCode(int httpStatus) {
        this.httpStatus = httpStatus;
    }

    @Override
    public int httpStatus() {
        return httpStatus;
    }
}
