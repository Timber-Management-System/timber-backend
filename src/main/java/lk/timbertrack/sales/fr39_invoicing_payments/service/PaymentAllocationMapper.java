package lk.timbertrack.sales.fr39_invoicing_payments.service;

import lk.timbertrack.sales.fr39_invoicing_payments.api.dto.PaymentAllocationRequest;
import lk.timbertrack.sales.fr39_invoicing_payments.api.dto.PaymentAllocationResponse;
import lk.timbertrack.sales.fr39_invoicing_payments.domain.PaymentAllocation;

/** Plain Java mapping between PaymentAllocation and its DTOs. Add a field here when you add a column. */
public final class PaymentAllocationMapper {

    private PaymentAllocationMapper() {
    }

    public static PaymentAllocationResponse toResponse(PaymentAllocation e) {
        return new PaymentAllocationResponse(
                e.getId(),
                e.getPaymentId(),
                e.getInvoiceId(),
                e.getAmount(),
                e.getAllocatedAt(),
                e.getVersion(),
                e.getCreatedAt(),
                e.getCreatedBy(),
                e.getUpdatedAt(),
                e.getUpdatedBy());
    }

    /** Copies the non-null request fields onto the entity (create and partial update). */
    public static void apply(PaymentAllocationRequest r, PaymentAllocation e) {
        if (r.invoiceId() != null) {
            e.setInvoiceId(r.invoiceId());
        }
        if (r.amount() != null) {
            e.setAmount(r.amount());
        }
    }
}
