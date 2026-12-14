package lk.timbertrack.core.web;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Body for workflow actions such as POST /{id}/approve: the version the user saw, and an optional reason
 * (required for reject, cancel, void, suspend and block).
 */
public record ActionRequest(@NotNull Long version, @Size(max = 1000) String reason) {
}
