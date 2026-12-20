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
                e.getLoadedLogs(),
                e.getReceivedLogs(),
                e.getMissingLogs(),
                e.getInvestigationCategory(),
                e.getInvestigationNote(),
                e.getStatus(),
                deriveTripStatus(e.getStatus()),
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
        if (r.loadedLogs() != null) {
            e.setLoadedLogs(r.loadedLogs());
        }
        if (r.receivedLogs() != null) {
            e.setReceivedLogs(r.receivedLogs());
        }
        if (r.missingLogs() != null) {
            e.setMissingLogs(r.missingLogs());
        }
        if (r.investigationCategory() != null) {
            e.setInvestigationCategory(r.investigationCategory().trim());
        }
        if (r.investigationNote() != null) {
            e.setInvestigationNote(r.investigationNote().trim());
        }
        if (r.reason() != null) {
            e.setReason(r.reason().trim());
        }
    }

    private static String deriveTripStatus(String status) {
        if (status == null) {
            return null;
        }
        return switch (status) {
            case "MATCHED", "APPROVED" -> "RECONCILED_MATCHED";
            case "FLAGGED" -> "DISCREPANCY_FLAGGED";
            case "PENDING" -> "ARRIVED_PENDING";
            default -> status;
        };
    }
}
