package lk.timbertrack.site.fr10_site_lot.service;

import lk.timbertrack.core.error.ErrorCode;

/** FR-10 error codes (the frontend's siteLot.errors messages). */
public enum SiteLotErrorCode implements ErrorCode {
    /** The same lot number is already registered on this site. */
    DUPLICATE_LOT(409),
    /** The site already has lots in another district. */
    SITE_DISTRICT_MISMATCH(422),
    /** The permit is not DRAFT, PENDING or ACTIVE, or it does not exist. */
    PERMIT_NOT_LINKABLE(422),
    /** The permit covers another site. */
    PERMIT_OTHER_SITE(422),
    /** The lot is on a permit already: the permit's lot list is changed on the permit (FR-05), not here. */
    PERMIT_LINKED(409),
    /** A closed lot, a closed site, or a lot that can't move because it has trees or a permit. */
    NOT_EDITABLE(409),
    /** BR-09: at least 10 characters. */
    REASON_REQUIRED(422),
    UNKNOWN_DISTRICT(422);

    private final int httpStatus;

    SiteLotErrorCode(int httpStatus) {
        this.httpStatus = httpStatus;
    }

    @Override
    public int httpStatus() {
        return httpStatus;
    }
}
