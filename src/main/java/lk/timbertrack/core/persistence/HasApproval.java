package lk.timbertrack.core.persistence;

import java.time.Instant;

/** Entities with approved_by (and maybe approved_at). Used by approve actions and BR-07 maker-checker. */
public interface HasApproval {

    Long getApprovedBy();

    void setApprovedBy(Long approvedBy);

    /** Entities that also have approved_at override this. */
    default void recordApprovedAt(Instant at) {
    }
}
