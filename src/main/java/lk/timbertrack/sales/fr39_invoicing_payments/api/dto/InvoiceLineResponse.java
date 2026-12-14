package lk.timbertrack.sales.fr39_invoicing_payments.api.dto;

import java.math.BigDecimal;
import java.time.Instant;

/** What the API returns for one sales.invoice_lines row. Secret columns are never included. */
public record InvoiceLineResponse(
        Long id,
        Long invoiceId,
        Long speciesId,
        String grade,
        BigDecimal quantityM3,
        BigDecimal unitPrice,
        BigDecimal taxRate,
        BigDecimal lineTotal,
        Long version,
        Instant createdAt,
        Long createdBy,
        Instant updatedAt,
        Long updatedBy) {
}
