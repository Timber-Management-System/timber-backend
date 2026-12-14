package lk.timbertrack.sales.fr41_returns_complaints.api.dto;

import jakarta.validation.constraints.Size;
import lk.timbertrack.core.web.OnCreate;

/**
 * Body for adding one sales.case_messages row under its parent. The parent id comes from the URL.
 */
public record CaseMessageRequest(
        Boolean internal,
        @Size(max = 4000) String body) {
}
