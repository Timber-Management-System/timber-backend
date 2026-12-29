package lk.timbertrack.licence.fr05_felling_permit.api.dto;

import jakarta.validation.constraints.Size;

/** Approve, reject, suspend or reinstate. A reason is required to reject, suspend or reinstate. */
public record PermitReasonRequest(@Size(max = 1000) String reason) {
}
