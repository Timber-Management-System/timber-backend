package lk.timbertrack.sales.fr39_invoicing_payments.api.dto;

import java.math.BigDecimal;
import java.time.Instant;

/** What the API returns for one sales.payment_allocations row. Secret columns are never included. */
public record PaymentAllocationResponse(
        Long id,
        Long paymentId,
        Long invoiceId,
        BigDecimal amount,
        Instant allocatedAt,
        Long version,
        Instant createdAt,
        Long createdBy,
        Instant updatedAt,
        Long updatedBy) {
}
