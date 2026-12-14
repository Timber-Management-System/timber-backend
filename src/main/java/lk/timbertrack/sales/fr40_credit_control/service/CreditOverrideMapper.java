package lk.timbertrack.sales.fr40_credit_control.service;

import lk.timbertrack.sales.fr40_credit_control.api.dto.CreditOverrideRequest;
import lk.timbertrack.sales.fr40_credit_control.api.dto.CreditOverrideResponse;
import lk.timbertrack.sales.fr40_credit_control.domain.CreditOverride;

/** Plain Java mapping between CreditOverride and its DTOs. Add a field here when you add a column. */
public final class CreditOverrideMapper {

    private CreditOverrideMapper() {
    }

    public static CreditOverrideResponse toResponse(CreditOverride e) {
        return new CreditOverrideResponse(
                e.getId(),
                e.getCustomerId(),
                e.getOrderId(),
                e.getAmountLkr(),
                e.getReason(),
                e.getStatus(),
                e.getRequestedBy(),
                e.getApprovedBy(),
                e.getVersion(),
                e.getCreatedAt(),
                e.getCreatedBy(),
                e.getUpdatedAt(),
                e.getUpdatedBy());
    }

    /** Copies the non-null request fields onto the entity (create and partial update). */
    public static void apply(CreditOverrideRequest r, CreditOverride e) {
        if (r.customerId() != null) {
            e.setCustomerId(r.customerId());
        }
        if (r.orderId() != null) {
            e.setOrderId(r.orderId());
        }
        if (r.amountLkr() != null) {
            e.setAmountLkr(r.amountLkr());
        }
        if (r.reason() != null) {
            e.setReason(r.reason());
        }
    }
}
