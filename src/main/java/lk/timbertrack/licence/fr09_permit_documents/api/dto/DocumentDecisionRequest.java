package lk.timbertrack.licence.fr09_permit_documents.api.dto;

import jakarta.validation.constraints.Size;

/** Verify (note optional) or reject (reason required), with an optional optimistic-lock version. */
public record DocumentDecisionRequest(@Size(max = 1000) String reason, Long version) {

    public DocumentDecisionRequest(String reason) {
        this(reason, null);
    }
}
