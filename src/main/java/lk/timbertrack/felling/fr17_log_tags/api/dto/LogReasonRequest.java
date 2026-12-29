package lk.timbertrack.felling.fr17_log_tags.api.dto;

import jakarta.validation.constraints.Size;

/** Body of POST /felling/logs/{id}/void: why the log was tagged by mistake (10 characters or more). */
public record LogReasonRequest(@Size(max = 1000) String reason) {
}
