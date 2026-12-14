package lk.timbertrack.sales.fr39_invoicing_payments.api.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

/** What the API returns for one sales.payments row. Secret columns are never included. */
public record PaymentResponse(
        Long id,
        String receiptNo,
        Long customerId,
        LocalDate paidOn,
        BigDecimal amount,
        String method,
        String reference,
        String status,
        BigDecimal unallocated,
        Long version,
        Instant createdAt,
        Long createdBy,
        Instant updatedAt,
        Long updatedBy) {
}
