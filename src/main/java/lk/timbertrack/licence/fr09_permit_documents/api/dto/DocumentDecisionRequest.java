package lk.timbertrack.licence.fr09_permit_documents.api.dto;

import jakarta.validation.constraints.Size;

/** Verify (note optional) or reject (reason required). */
public record DocumentDecisionRequest(@Size(max = 1000) String reason) {
}
