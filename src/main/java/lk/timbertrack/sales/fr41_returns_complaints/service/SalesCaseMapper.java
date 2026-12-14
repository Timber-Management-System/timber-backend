package lk.timbertrack.sales.fr41_returns_complaints.service;

import lk.timbertrack.sales.fr41_returns_complaints.api.dto.SalesCaseRequest;
import lk.timbertrack.sales.fr41_returns_complaints.api.dto.SalesCaseResponse;
import lk.timbertrack.sales.fr41_returns_complaints.domain.SalesCase;

/** Plain Java mapping between SalesCase and its DTOs. Add a field here when you add a column. */
public final class SalesCaseMapper {

    private SalesCaseMapper() {
    }

    public static SalesCaseResponse toResponse(SalesCase e) {
        return new SalesCaseResponse(
                e.getId(),
                e.getCaseNo(),
                e.getType(),
                e.getCustomerId(),
                e.getInvoiceId(),
                e.getOrderId(),
                e.getChannel(),
                e.getCategory(),
                e.getDescription(),
                e.getStatus(),
                e.getAssignedTo(),
                e.getRaisedAt(),
                e.getDueBy(),
                e.getVersion(),
                e.getCreatedAt(),
                e.getCreatedBy(),
                e.getUpdatedAt(),
                e.getUpdatedBy());
    }

    /** Copies the non-null request fields onto the entity (create and partial update). */
    public static void apply(SalesCaseRequest r, SalesCase e) {
        if (r.type() != null) {
            e.setType(r.type());
        }
        if (r.customerId() != null) {
            e.setCustomerId(r.customerId());
        }
        if (r.invoiceId() != null) {
            e.setInvoiceId(r.invoiceId());
        }
        if (r.orderId() != null) {
            e.setOrderId(r.orderId());
        }
        if (r.channel() != null) {
            e.setChannel(r.channel());
        }
        if (r.category() != null) {
            e.setCategory(r.category());
        }
        if (r.description() != null) {
            e.setDescription(r.description());
        }
        if (r.assignedTo() != null) {
            e.setAssignedTo(r.assignedTo());
        }
        if (r.dueBy() != null) {
            e.setDueBy(r.dueBy());
        }
    }
}
