package lk.timbertrack.sales.fr41_returns_complaints.service;

import lk.timbertrack.sales.fr41_returns_complaints.api.dto.CaseItemRequest;
import lk.timbertrack.sales.fr41_returns_complaints.api.dto.CaseItemResponse;
import lk.timbertrack.sales.fr41_returns_complaints.domain.CaseItem;

/** Plain Java mapping between CaseItem and its DTOs. Add a field here when you add a column. */
public final class CaseItemMapper {

    private CaseItemMapper() {
    }

    public static CaseItemResponse toResponse(CaseItem e) {
        return new CaseItemResponse(
                e.getId(),
                e.getCaseId(),
                e.getInvoiceLineId(),
                e.getStockItemId(),
                e.getQuantityM3(),
                e.getReason(),
                e.getVersion(),
                e.getCreatedAt(),
                e.getCreatedBy(),
                e.getUpdatedAt(),
                e.getUpdatedBy());
    }

    /** Copies the non-null request fields onto the entity (create and partial update). */
    public static void apply(CaseItemRequest r, CaseItem e) {
        if (r.invoiceLineId() != null) {
            e.setInvoiceLineId(r.invoiceLineId());
        }
        if (r.stockItemId() != null) {
            e.setStockItemId(r.stockItemId());
        }
        if (r.quantityM3() != null) {
            e.setQuantityM3(r.quantityM3());
        }
        if (r.reason() != null) {
            e.setReason(r.reason());
        }
    }
}
