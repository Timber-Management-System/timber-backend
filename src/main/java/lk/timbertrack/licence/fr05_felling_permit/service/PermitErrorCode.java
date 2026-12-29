package lk.timbertrack.licence.fr05_felling_permit.service;

import lk.timbertrack.core.error.ErrorCode;

/** FR-05 error codes (the frontend's fellingPermit.errors.* messages). */
public enum PermitErrorCode implements ErrorCode {
    /** BR-06: the licence is missing, not active or already expired. */
    LICENCE_EXPIRED(422),
    /** BR-06: the licence must cover the whole permit period. */
    LICENCE_ENDS_BEFORE_PERMIT(422),
    /** BR-02: a protected species can never be on a felling permit. */
    SPECIES_PROTECTED(422),
    DUPLICATE_PERMIT_NO(409),
    QUOTA_BELOW_USED(422),
    /** BR-09: at least 10 characters. */
    REASON_REQUIRED(422),
    NOT_EDITABLE(409),
    ALREADY_DECIDED(409);

    private final int httpStatus;

    PermitErrorCode(int httpStatus) {
        this.httpStatus = httpStatus;
    }

    @Override
    public int httpStatus() {
        return httpStatus;
    }
}
