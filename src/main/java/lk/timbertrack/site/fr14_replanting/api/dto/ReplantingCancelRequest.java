package lk.timbertrack.site.fr14_replanting.api.dto;

import jakarta.validation.constraints.Size;

/** Cancel a job that will not happen: a reason of at least 10 characters (BR-09). */
public record ReplantingCancelRequest(@Size(max = 1000) String reason) {
}
