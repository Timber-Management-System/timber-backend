package lk.timbertrack.sales.fr39_invoicing_payments.service;

import lk.timbertrack.sales.fr39_invoicing_payments.api.dto.PaymentRequest;
import lk.timbertrack.sales.fr39_invoicing_payments.api.dto.PaymentResponse;
import lk.timbertrack.sales.fr39_invoicing_payments.domain.Payment;

/** Plain Java mapping between Payment and its DTOs. Add a field here when you add a column. */
public final class PaymentMapper {

    private PaymentMapper() {
    }

    public static PaymentResponse toResponse(Payment e) {
        return new PaymentResponse(
                e.getId(),
                e.getReceiptNo(),
                e.getCustomerId(),
                e.getPaidOn(),
                e.getAmount(),
                e.getMethod(),
                e.getReference(),
                e.getStatus(),
                e.getUnallocated(),
                e.getVersion(),
                e.getCreatedAt(),
                e.getCreatedBy(),
                e.getUpdatedAt(),
                e.getUpdatedBy());
    }

    /** Copies the non-null request fields onto the entity (create and partial update). */
    public static void apply(PaymentRequest r, Payment e) {
        if (r.customerId() != null) {
            e.setCustomerId(r.customerId());
        }
        if (r.paidOn() != null) {
            e.setPaidOn(r.paidOn());
        }
        if (r.amount() != null) {
            e.setAmount(r.amount());
        }
        if (r.method() != null) {
            e.setMethod(r.method());
        }
        if (r.reference() != null) {
            e.setReference(r.reference());
        }
    }
}
