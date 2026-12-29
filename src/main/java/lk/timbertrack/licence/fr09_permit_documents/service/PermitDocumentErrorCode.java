package lk.timbertrack.licence.fr09_permit_documents.service;

import lk.timbertrack.core.error.ErrorCode;

/** FR-09 error codes. */
public enum PermitDocumentErrorCode implements ErrorCode {
    /** BR-06: an expired or closed permit or licence takes no new operational uploads. */
    BR06_PERMIT_EXPIRED(409),
    ALREADY_DECIDED(409),
    /** The SHA-256 the browser worked out does not match the bytes the server received. */
    CHECKSUM_MISMATCH(422),
    /** Only the latest revision of an uploaded document can be replaced. */
    NOT_REPLACEABLE(409),
    REASON_REQUIRED(422),
    /** Documents are PDF, JPEG or PNG. */
    INVALID_FILE(400);

    private final int httpStatus;

    PermitDocumentErrorCode(int httpStatus) {
        this.httpStatus = httpStatus;
    }

    @Override
    public int httpStatus() {
        return httpStatus;
    }
}
