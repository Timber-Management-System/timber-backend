package lk.timbertrack.site.fr13_protected_species.service;

import lk.timbertrack.core.error.ErrorCode;

/** FR-13 error codes (the frontend's speciesPage.error messages). */
public enum ProtectedSpeciesErrorCode implements ErrorCode {
    /** Not a species in master data (FR-57): add it there first. */
    UNKNOWN_SPECIES(422),
    /** The species is already on the list. */
    DUPLICATE(409),
    /** BR-09: an edit needs a reason of at least 10 characters. */
    REASON_REQUIRED(422);

    private final int httpStatus;

    ProtectedSpeciesErrorCode(int httpStatus) {
        this.httpStatus = httpStatus;
    }

    @Override
    public int httpStatus() {
        return httpStatus;
    }
}
