package lk.timbertrack.licence.fr04_company_licence.service;

import lk.timbertrack.core.error.ErrorCode;

/** FR-04 error codes (the frontend's licences.error.* messages). */
public enum LicenceErrorCode implements ErrorCode {
    LICENCE_NOT_FOUND(404),
    DUPLICATE_LICENCE(409),
    /** A correction that changes nothing. */
    NO_CHANGES(422),
    /** A renewal must end after the current expiry date. */
    RENEWAL_NOT_LATER(422),
    /** Licence documents are PDF, JPEG or PNG of at most 5 MB (FR-04.5). */
    INVALID_FILE(400);

    private final int httpStatus;

    LicenceErrorCode(int httpStatus) {
        this.httpStatus = httpStatus;
    }

    @Override
    public int httpStatus() {
        return httpStatus;
    }
}
