package lk.timbertrack.site.fr11_tree_survey.service;

import lk.timbertrack.core.error.ErrorCode;

/** FR-11 error codes (the frontend's treeSurvey.errors messages). */
public enum TreeErrorCode implements ErrorCode {
    /** The lot does not exist. */
    UNKNOWN_LOT(422),
    /** Trees can't be added to a closed lot (FR-10). */
    LOT_CLOSED(409),
    /** Not an active species in master data (FR-57). */
    UNKNOWN_SPECIES(422),
    /** Approved and felled trees are not edited: FR-12 / FR-16 own them from then on. */
    NOT_EDITABLE(409),
    /** The status change is not allowed from the tree's current status. */
    STATUS_CHANGE_NOT_ALLOWED(409),
    /** One or more CSV rows are wrong; details.errors lists them (row, message). Nothing was saved. */
    IMPORT_FAILED(422);

    private final int httpStatus;

    TreeErrorCode(int httpStatus) {
        this.httpStatus = httpStatus;
    }

    @Override
    public int httpStatus() {
        return httpStatus;
    }
}
