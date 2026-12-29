package lk.timbertrack.felling.fr19_offline_capture.api.dto;

import com.fasterxml.jackson.databind.JsonNode;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

/**
 * POST /field-capture/entries/{clientId}/resolve for an entry in CONFLICT.
 * KEEP_DEVICE writes the phone's values over the server's (logged in the audit trail, BR-09); KEEP_SERVER changes nothing.
 * {@code data} is the phone's copy; when left out, the copy sent with the entry is used.
 */
public record ResolveConflictRequest(
        @NotBlank @Pattern(regexp = "KEEP_DEVICE|KEEP_SERVER", message = "must be KEEP_DEVICE or KEEP_SERVER") String resolution,
        JsonNode data) {
}
