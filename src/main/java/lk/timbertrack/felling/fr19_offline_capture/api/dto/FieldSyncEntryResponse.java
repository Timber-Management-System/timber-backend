package lk.timbertrack.felling.fr19_offline_capture.api.dto;

import com.fasterxml.jackson.databind.JsonNode;
import java.time.Instant;
import java.util.UUID;

/** What the API returns for one felling.field_sync_entries row. Secret columns are never included. */
public record FieldSyncEntryResponse(
        Long id,
        UUID clientUuid,
        String deviceId,
        Long userId,
        String entityType,
        JsonNode payload,
        String status,
        String error,
        Long resultId,
        Instant receivedAt,
        Long version,
        Instant createdAt,
        Long createdBy,
        Instant updatedAt,
        Long updatedBy) {
}
