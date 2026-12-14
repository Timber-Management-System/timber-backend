package lk.timbertrack.sales.fr43_export_sales.api.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

/** What the API returns for one sales.export_sales row. Secret columns are never included. */
public record ExportSaleResponse(
        Long id,
        String reference,
        Long orderId,
        Long customerId,
        String destination,
        String incoterm,
        String currency,
        BigDecimal totalValue,
        String containerNo,
        LocalDate etd,
        String status,
        String docStatus,
        Long version,
        Instant createdAt,
        Long createdBy,
        Instant updatedAt,
        Long updatedBy) {
}
