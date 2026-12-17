package lk.timbertrack.felling.fr19_offline_capture.api.dto;

import com.fasterxml.jackson.databind.JsonNode;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * POST /field-capture/sync: a batch of entries captured offline, in the order they were captured.
 * Send a felled tree before the logs cut from it.
 */
public record SyncRequest(
        @Size(max = 255) String deviceId,
        @NotEmpty @Size(max = SyncRequest.MAX_ENTRIES) List<@Valid @NotNull Entry> entries) {

    public static final int MAX_ENTRIES = 200;

    /**
     * One offline entry.
     *
     * @param clientUuid the phone's id for the entry; sending it again never creates a second row
     * @param entityType FELLED_TREE (payload = the FR-16 felled tree body) or LOG (payload = the FR-17 log body;
     *                   instead of felledTreeId it may carry felledTreeClientUuid, the clientUuid of a FELLED_TREE entry)
     * @param capturedAt when the entry was made on the phone
     */
    public record Entry(
            @NotNull UUID clientUuid,
            @NotBlank @Pattern(regexp = "FELLED_TREE|LOG", message = "must be FELLED_TREE or LOG") String entityType,
            @NotNull JsonNode payload,
            Instant capturedAt) {
    }
}
