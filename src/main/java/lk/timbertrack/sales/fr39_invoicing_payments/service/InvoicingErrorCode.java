package lk.timbertrack.sales.fr39_invoicing_payments.service;

import lk.timbertrack.core.error.ErrorCode;

/** FR-39 error codes: the frontend shows them as invoicing.errors.<code>. details.field names the form field where there is one. */
public enum InvoicingErrorCode implements ErrorCode {
    UNKNOWN_CUSTOMER(422),
    UNKNOWN_ORDER(422),
    /** The order belongs to another customer. */
    ORDER_CUSTOMER_MISMATCH(422),
    /** Only orders that are ready, dispatched or delivered are invoiced. */
    ORDER_NOT_READY(409),
    /** The order already has an invoice that is not void. */
    ORDER_ALREADY_INVOICED(409),
    /** Dates or amounts that don't fit (details.field). */
    INVALID_INPUT(422),
    /** Issued and void invoices, and cleared or bounced payments, are not changed any more. */
    NOT_EDITABLE(409),
    /** BR-09: at least 10 characters. */
    REASON_REQUIRED(422),
    /** An invoice with payments allocated to it is corrected with a credit note (FR-41), not voided. */
    HAS_PAYMENTS(409),
    /** An invoice with an approved or pending credit note is not voided. */
    HAS_CREDIT_NOTES(409),
    /** Bank transfers, cheques and cards need a reference. */
    REFERENCE_REQUIRED(422),
    /** More is allocated than the payment amount. */
    OVER_ALLOCATED(422),
    /** An allocation is more than the invoice still owes, or the invoice is not open for payment. */
    ALLOCATION_EXCEEDS_BALANCE(422);

    private final int httpStatus;

    InvoicingErrorCode(int httpStatus) {
        this.httpStatus = httpStatus;
    }

    @Override
    public int httpStatus() {
        return httpStatus;
    }
}
