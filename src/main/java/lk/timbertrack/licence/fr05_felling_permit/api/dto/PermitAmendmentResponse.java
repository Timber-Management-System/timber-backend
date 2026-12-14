package lk.timbertrack.licence.fr05_felling_permit.api.dto;

import com.fasterxml.jackson.databind.JsonNode;
import java.time.Instant;

/** What the API returns for one licence.permit_amendments row. Secret columns are never included. */
public record PermitAmendmentResponse(
        Long id,
        Long permitId,
        String amendmentNo,
        String reason,
        JsonNode oldValues,
        JsonNode newValues,
        String status,
        Long approvedBy,
        Long version,
        Instant createdAt,
        Long createdBy,
        Instant updatedAt,
        Long updatedBy) {
}
