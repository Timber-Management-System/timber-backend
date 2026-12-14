package lk.timbertrack.sales.fr39_invoicing_payments.api.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

/** What the API returns for one sales.invoices row. Secret columns are never included. */
public record InvoiceResponse(
        Long id,
        String invoiceNo,
        Long customerId,
        Long orderId,
        Long dispatchId,
        LocalDate issueDate,
        LocalDate dueDate,
        BigDecimal subtotal,
        BigDecimal taxTotal,
        BigDecimal total,
        BigDecimal paidTotal,
        String status,
        String voidReason,
        Long version,
        Instant createdAt,
        Long createdBy,
        Instant updatedAt,
        Long updatedBy) {
}
