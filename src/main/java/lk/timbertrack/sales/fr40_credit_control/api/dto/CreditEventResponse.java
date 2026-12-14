package lk.timbertrack.sales.fr40_credit_control.api.dto;

import java.time.Instant;

/** What the API returns for one sales.credit_events row. Secret columns are never included. */
public record CreditEventResponse(
        Long id,
        Long customerId,
        String event,
        String fromValue,
        String toValue,
        String note,
        Long byUser,
        Instant at,
        Long version,
        Instant createdAt,
        Long createdBy,
        Instant updatedAt,
        Long updatedBy) {
}
