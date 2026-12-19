package lk.timbertrack.sales.fr41_returns_complaints.service;

import lk.timbertrack.core.error.ErrorCode;

/** Errors of FR-41 returns and complaints. The codes match returns.errors.* in the frontend. */
public enum ReturnsErrorCode implements ErrorCode {
    /** BR-09: a rejection needs a reason of 10+ characters. */
    REASON_REQUIRED(422),
    /** The description, note or message is missing or too short. */
    TEXT_REQUIRED(422),
    /** A return needs at least one item. */
    NO_ITEMS(422),
    /** An item is not on the invoice, or its quantity is 0 or more than invoiced. */
    BAD_QUANTITY(422),
    /** The inspection accepted more than the customer sent back. */
    ACCEPTED_TOO_HIGH(422),
    /** The credit note is more than what is left to credit on the invoice. */
    AMOUNT_TOO_HIGH(422),
    /** A credit note needs an amount above 0. */
    AMOUNT_REQUIRED(422),
    /** A return, or a credit note, needs an invoice. */
    INVOICE_REQUIRED(422),
    /** The invoice is not this customer's, or is not issued. */
    WRONG_INVOICE(422),
    /** The case is not in a status that allows this step. */
    WRONG_STATUS(409),
    /** BR-07: nobody approves a resolution they proposed. */
    SELF_APPROVAL(403),
    /** Yard approvers may approve write-offs and re-grades, not credit notes. */
    NOT_AN_APPROVER(403);

    private final int httpStatus;

    ReturnsErrorCode(int httpStatus) {
        this.httpStatus = httpStatus;
    }

    @Override
    public int httpStatus() {
        return httpStatus;
    }
}
