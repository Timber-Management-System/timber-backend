package lk.timbertrack.felling.fr16_felled_trees.service;

import lk.timbertrack.core.error.ErrorCode;

/**
 * FR-16 error codes; the page shows felledTrees.failure.{code}. details.field names the form field where there is one.
 * Quota refusals keep the FR-06 codes (QUOTA_EXCEEDED, QUOTA_EXHAUSTED ...).
 */
public enum FelledTreeErrorCode implements ErrorCode {
    NOT_FOUND(404),
    /** A voided record can't be changed or voided again. */
    VOIDED(409),
    TREE_NOT_FOUND(422),
    /** BR-02: a protected species is never felled. */
    TREE_PROTECTED(422),
    TREE_NOT_APPROVED(422),
    TREE_ALREADY_FELLED(409),
    /** The lot has no felling permit. */
    NO_PERMIT(422),
    UNKNOWN_WORK_ORDER(422),
    /** The work order is completed or cancelled, or is for another lot. */
    WORK_ORDER_CLOSED(409),
    UNKNOWN_TEAM(422),
    UNKNOWN_COORDINATOR(422),
    /** The tree still has logs (FR-17): void them first. */
    HAS_LOGS(409),
    INVALID_INPUT(422);

    private final int httpStatus;

    FelledTreeErrorCode(int httpStatus) {
        this.httpStatus = httpStatus;
    }

    @Override
    public int httpStatus() {
        return httpStatus;
    }
}
