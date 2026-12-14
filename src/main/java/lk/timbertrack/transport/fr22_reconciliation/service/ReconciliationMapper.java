package lk.timbertrack.transport.fr22_reconciliation.service;

import lk.timbertrack.transport.fr22_reconciliation.api.dto.ReconciliationRequest;
import lk.timbertrack.transport.fr22_reconciliation.api.dto.ReconciliationResponse;
import lk.timbertrack.transport.fr22_reconciliation.domain.Reconciliation;

/** Plain Java mapping between Reconciliation and its DTOs. Add a field here when you add a column. */
public final class ReconciliationMapper {

    private ReconciliationMapper() {
    }

    public static ReconciliationResponse toResponse(Reconciliation e) {
        return new ReconciliationResponse(
                e.getId(),
                e.getTripId(),
                e.getExpectedM3(),
                e.getReceivedM3(),
                e.getDifferenceM3(),
                e.getDifferencePct(),
                e.getStatus(),
                e.getReason(),
                e.getApprovedBy(),
                e.getApprovedAt(),
                e.getVersion(),
                e.getCreatedAt(),
                e.getCreatedBy(),
                e.getUpdatedAt(),
                e.getUpdatedBy());
    }

    /** Copies the non-null request fields onto the entity (create and partial update). */
    public static void apply(ReconciliationRequest r, Reconciliation e) {
        if (r.tripId() != null) {
            e.setTripId(r.tripId());
        }
        if (r.expectedM3() != null) {
            e.setExpectedM3(r.expectedM3());
        }
        if (r.receivedM3() != null) {
            e.setReceivedM3(r.receivedM3());
        }
        if (r.differenceM3() != null) {
            e.setDifferenceM3(r.differenceM3());
        }
        if (r.differencePct() != null) {
            e.setDifferencePct(r.differencePct());
        }
        if (r.reason() != null) {
            e.setReason(r.reason());
        }
    }
}
