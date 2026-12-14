package lk.timbertrack.sales.fr40_credit_control.service;

import lk.timbertrack.sales.fr40_credit_control.api.dto.CreditEventRequest;
import lk.timbertrack.sales.fr40_credit_control.api.dto.CreditEventResponse;
import lk.timbertrack.sales.fr40_credit_control.domain.CreditEvent;

/** Plain Java mapping between CreditEvent and its DTOs. Add a field here when you add a column. */
public final class CreditEventMapper {

    private CreditEventMapper() {
    }

    public static CreditEventResponse toResponse(CreditEvent e) {
        return new CreditEventResponse(
                e.getId(),
                e.getCustomerId(),
                e.getEvent(),
                e.getFromValue(),
                e.getToValue(),
                e.getNote(),
                e.getByUser(),
                e.getAt(),
                e.getVersion(),
                e.getCreatedAt(),
                e.getCreatedBy(),
                e.getUpdatedAt(),
                e.getUpdatedBy());
    }

    /** Copies the non-null request fields onto the entity (create and partial update). */
    public static void apply(CreditEventRequest r, CreditEvent e) {
        if (r.customerId() != null) {
            e.setCustomerId(r.customerId());
        }
        if (r.event() != null) {
            e.setEvent(r.event());
        }
        if (r.fromValue() != null) {
            e.setFromValue(r.fromValue());
        }
        if (r.toValue() != null) {
            e.setToValue(r.toValue());
        }
        if (r.note() != null) {
            e.setNote(r.note());
        }
    }
}
