package lk.timbertrack.licence.fr09_permit_documents.api.dto;

import jakarta.validation.constraints.Size;

/** Place (active = true) or release a legal hold. A reason is always required (BR-09). */
public record LegalHoldRequest(boolean active, @Size(max = 1000) String reason, Long version) {

    public LegalHoldRequest(boolean active, String reason) {
        this(active, reason, null);
    }
}
