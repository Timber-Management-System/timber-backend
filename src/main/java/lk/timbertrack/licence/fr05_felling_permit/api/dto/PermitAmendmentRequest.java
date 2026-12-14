package lk.timbertrack.licence.fr05_felling_permit.api.dto;

import com.fasterxml.jackson.databind.JsonNode;
import jakarta.validation.constraints.Size;
import lk.timbertrack.core.web.OnCreate;

/**
 * Body for adding one licence.permit_amendments row under its parent. The parent id comes from the URL.
 */
public record PermitAmendmentRequest(
        @Size(max = 64) String amendmentNo,
        @Size(max = 4000) String reason,
        JsonNode oldValues,
        JsonNode newValues) {
}
