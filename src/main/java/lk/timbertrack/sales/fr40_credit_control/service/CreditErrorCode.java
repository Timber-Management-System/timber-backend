package lk.timbertrack.sales.fr40_credit_control.service;

import lk.timbertrack.core.error.ErrorCode;

/** FR-40 error codes: the frontend shows them as creditControl.errors.<code>. */
public enum CreditErrorCode implements ErrorCode {
    /** BR-09: at least 10 characters. */
    REASON_REQUIRED(422),
    /** BR-07: the person who asked for an override does not decide it. */
    SELF_APPROVAL(403),
    NOT_PENDING(409),
    /** The order fits in the customer's credit limit. */
    NOT_NEEDED(409),
    /** The hold is already set (or released), or the limit is already that amount. */
    NO_CHANGE(409),
    /** A customer on hold gets no override: release the hold first. */
    CUSTOMER_ON_HOLD(409),
    /** The order already has an open or approved override request. */
    ALREADY_REQUESTED(409),
    /** Invoiced, delivered or cancelled orders need no override. */
    ORDER_NOT_ELIGIBLE(409),
    INVALID_LIMIT(422),
    /** The customer has no e-mail address for the reminder. */
    NO_EMAIL(422);

    private final int httpStatus;

    CreditErrorCode(int httpStatus) {
        this.httpStatus = httpStatus;
    }

    @Override
    public int httpStatus() {
        return httpStatus;
    }
}
