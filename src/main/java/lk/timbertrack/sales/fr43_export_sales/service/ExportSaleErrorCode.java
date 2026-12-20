package lk.timbertrack.sales.fr43_export_sales.service;

import lk.timbertrack.core.error.ErrorCode;

/** FR-43 export sale page error codes. */
public enum ExportSaleErrorCode implements ErrorCode {
    NOT_FOUND(404),
    UNKNOWN_DOCUMENT(404),
    /** The order is past the stage where Sales can change it. */
    NOT_EDITABLE(409),
    /** During a revision only the fields (or documents) on the checklist can change. */
    FIELD_LOCKED(409),
    DOCUMENT_LOCKED(409),
    DOCUMENT_NOT_UPLOADED(409),
    NOT_VERIFIABLE(409),
    NOT_REVISABLE(409),
    NOT_IN_REVISION(409),
    /** Some documents on the revision checklist are still missing or defective. */
    REVISION_DOCS_PENDING(409),
    /** A document is marked defective: send it back for revision or verify a replacement first. */
    DEFECTIVE_DOCUMENTS(409),
    ALREADY_DECIDED(409),
    NOT_DISPATCHABLE(409),
    DEFECT_NOTE_REQUIRED(422),
    REVISION_ITEMS_REQUIRED(422),
    REASON_REQUIRED(422),
    DISPATCH_BEFORE_ORDER(422),
    /** A field needed to submit for document clearance is missing (details.field). */
    INCOMPLETE(422),
    INVALID_INPUT(422);

    private final int httpStatus;

    ExportSaleErrorCode(int httpStatus) {
        this.httpStatus = httpStatus;
    }

    @Override
    public int httpStatus() {
        return httpStatus;
    }
}
