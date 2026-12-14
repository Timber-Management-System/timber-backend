package lk.timbertrack.sales.fr41_returns_complaints.api.dto;

import java.time.Instant;

/** What the API returns for one sales.case_messages row. Secret columns are never included. */
public record CaseMessageResponse(
        Long id,
        Long caseId,
        Long authorId,
        Boolean internal,
        String body,
        Instant sentAt,
        Long version,
        Instant createdAt,
        Long createdBy,
        Instant updatedAt,
        Long updatedBy) {
}
