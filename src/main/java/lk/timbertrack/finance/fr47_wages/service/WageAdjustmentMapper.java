package lk.timbertrack.finance.fr47_wages.service;

import lk.timbertrack.finance.fr47_wages.api.dto.WageAdjustmentRequest;
import lk.timbertrack.finance.fr47_wages.api.dto.WageAdjustmentResponse;
import lk.timbertrack.finance.fr47_wages.domain.WageAdjustment;

/** Plain Java mapping between WageAdjustment and its DTOs. Add a field here when you add a column. */
public final class WageAdjustmentMapper {

    private WageAdjustmentMapper() {
    }

    public static WageAdjustmentResponse toResponse(WageAdjustment e) {
        return new WageAdjustmentResponse(
                e.getId(),
                e.getWageRecordId(),
                e.getAmount(),
                e.getReason(),
                e.getStatus(),
                e.getApprovedBy(),
                e.getVersion(),
                e.getCreatedAt(),
                e.getCreatedBy(),
                e.getUpdatedAt(),
                e.getUpdatedBy());
    }

    /** Copies the non-null request fields onto the entity (create and partial update). */
    public static void apply(WageAdjustmentRequest r, WageAdjustment e) {
        if (r.amount() != null) {
            e.setAmount(r.amount());
        }
        if (r.reason() != null) {
            e.setReason(r.reason());
        }
    }
}
