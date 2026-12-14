package lk.timbertrack.sales.fr41_returns_complaints.api.dto;

import java.time.Instant;
import java.time.LocalDate;

/** What the API returns for one sales.cases row. Secret columns are never included. */
public record SalesCaseResponse(
        Long id,
        String caseNo,
        String type,
        Long customerId,
        Long invoiceId,
        Long orderId,
        String channel,
        String category,
        String description,
        String status,
        Long assignedTo,
        Instant raisedAt,
        LocalDate dueBy,
        Long version,
        Instant createdAt,
        Long createdBy,
        Instant updatedAt,
        Long updatedBy) {
}
