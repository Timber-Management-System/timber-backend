package lk.timbertrack.licence.fr09_permit_documents.api.dto;

import java.time.LocalDate;

/** A licence or permit a document can be linked to (FR-04, FR-05, FR-08). expired = BR-06 blocks new uploads. */
public record LinkablePermitView(String ref, String category, String note, boolean expired, LocalDate expiryDate) {
}
