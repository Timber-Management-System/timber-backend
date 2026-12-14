package lk.timbertrack.sales.fr41_returns_complaints.service;

import lk.timbertrack.sales.fr41_returns_complaints.api.dto.CreditNoteRequest;
import lk.timbertrack.sales.fr41_returns_complaints.api.dto.CreditNoteResponse;
import lk.timbertrack.sales.fr41_returns_complaints.domain.CreditNote;

/** Plain Java mapping between CreditNote and its DTOs. Add a field here when you add a column. */
public final class CreditNoteMapper {

    private CreditNoteMapper() {
    }

    public static CreditNoteResponse toResponse(CreditNote e) {
        return new CreditNoteResponse(
                e.getId(),
                e.getCreditNoteNo(),
                e.getInvoiceId(),
                e.getCaseId(),
                e.getAmount(),
                e.getReason(),
                e.getStatus(),
                e.getApprovedBy(),
                e.getVersion(),
                e.getCreatedAt(),
                e.getCreatedBy(),
                e.getUpdatedAt(),
                e.getUpdatedBy());
    }

    /** Copies the non-null request fields onto the entity (create and partial update). */
    public static void apply(CreditNoteRequest r, CreditNote e) {
        if (r.invoiceId() != null) {
            e.setInvoiceId(r.invoiceId());
        }
        if (r.caseId() != null) {
            e.setCaseId(r.caseId());
        }
        if (r.amount() != null) {
            e.setAmount(r.amount());
        }
        if (r.reason() != null) {
            e.setReason(r.reason());
        }
    }
}
