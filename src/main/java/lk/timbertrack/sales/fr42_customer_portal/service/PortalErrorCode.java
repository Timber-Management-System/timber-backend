package lk.timbertrack.sales.fr42_customer_portal.service;

import lk.timbertrack.core.error.ErrorCode;

/** FR-42 error codes: the frontend shows them as portal.errors.&lt;code&gt;. */
public enum PortalErrorCode implements ErrorCode {
    /** The signed-in user is not linked to a customer account. */
    NOT_LINKED(403),
    /** The customer's portal access is suspended. */
    SUSPENDED(403),
    /** The description (10+ characters) or message is missing. */
    TEXT_REQUIRED(422),
    /** BR-09: suspending or reactivating needs a reason of 10+ characters. */
    REASON_REQUIRED(422),
    /** The customer has no contact e-mail to invite. */
    NO_EMAIL(422),
    /** Not allowed in the current state (suspended customer, closed case, ...). */
    WRONG_STATUS(409),
    /** The contact e-mail already belongs to another user. */
    EMAIL_IN_USE(409);

    private final int httpStatus;

    PortalErrorCode(int httpStatus) {
        this.httpStatus = httpStatus;
    }

    @Override
    public int httpStatus() {
        return httpStatus;
    }
}
