package lk.timbertrack.felling.fr19_offline_capture.api.dto;

import com.fasterxml.jackson.databind.JsonNode;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.UUID;
import lk.timbertrack.core.web.OnCreate;
import lk.timbertrack.core.web.OnUpdate;

/**
 * Body for create (POST) and update (PUT) of felling.field_sync_entries.
 * PUT changes only the fields that are not null, and needs the current {@code version} (409 VERSION_CONFLICT if stale).
 * Server-filled fields (status, approvals, totals, audit columns) are not accepted here.
 */
public record FieldSyncEntryRequest(
        @NotNull(groups = OnCreate.class) UUID clientUuid,
        @Size(max = 255) String deviceId,
        @NotBlank(groups = OnCreate.class) @Size(max = 64) String entityType,
        @NotNull(groups = OnCreate.class) JsonNode payload,
        @Size(max = 4000) String error,
        Long resultId,
        @NotNull(groups = OnUpdate.class) Long version) {
}
