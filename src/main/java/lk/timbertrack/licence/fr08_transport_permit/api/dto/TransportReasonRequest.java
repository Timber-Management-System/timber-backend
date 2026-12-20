package lk.timbertrack.licence.fr08_transport_permit.api.dto;

import jakarta.validation.constraints.Size;

/** Approve (reason optional), reject (reason required), or dispatch (optional optimistic-lock version). */
public record TransportReasonRequest(@Size(max = 1000) String reason, Long version) {

    public TransportReasonRequest(String reason) {
        this(reason, null);
    }
}
