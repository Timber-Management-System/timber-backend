package lk.timbertrack.admin.fr57_master_data.service;

import lk.timbertrack.core.error.ErrorCode;

/** FR-57 error codes (SDD 11.3). */
public enum MasterDataErrorCode implements ErrorCode {
    /** A species code is unique for ever, also after deactivation (FR-57.1). */
    DUPLICATE_CODE(409),
    /** A species with open permits or stock on hand cannot be deactivated. */
    SPECIES_IN_USE(409),
    /** A new tax rate starts after the approved one it replaces: past rates are never rewritten. */
    TAX_RATE_DATE(422),
    /** BR-07: one change of the grade rules waits for approval at a time. */
    APPROVAL_PENDING(409),
    /** The grade rules list every active sawn timber grade once. */
    GRADE_RULES(422),
    /** BR-02: protection set on the legal register is removed there, not from the species form. */
    PROTECTED_BY_REGISTER(409),
    /** A unit that active product sizes are sold in cannot be deactivated. */
    UNIT_IN_USE(409);

    private final int httpStatus;

    MasterDataErrorCode(int httpStatus) {
        this.httpStatus = httpStatus;
    }

    @Override
    public int httpStatus() {
        return httpStatus;
    }
}
