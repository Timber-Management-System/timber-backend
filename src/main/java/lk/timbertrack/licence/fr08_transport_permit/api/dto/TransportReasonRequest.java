package lk.timbertrack.licence.fr08_transport_permit.api.dto;

import jakarta.validation.constraints.Size;

/** Approve (reason optional) or reject (reason required). */
public record TransportReasonRequest(@Size(max = 1000) String reason) {
}
