package lk.timbertrack.sales.fr39_invoicing_payments.service;

import lk.timbertrack.sales.fr39_invoicing_payments.api.dto.InvoiceRequest;
import lk.timbertrack.sales.fr39_invoicing_payments.api.dto.InvoiceResponse;
import lk.timbertrack.sales.fr39_invoicing_payments.domain.Invoice;

/** Plain Java mapping between Invoice and its DTOs. Add a field here when you add a column. */
public final class InvoiceMapper {

    private InvoiceMapper() {
    }

    public static InvoiceResponse toResponse(Invoice e) {
        return new InvoiceResponse(
                e.getId(),
                e.getInvoiceNo(),
                e.getCustomerId(),
                e.getOrderId(),
                e.getDispatchId(),
                e.getIssueDate(),
                e.getDueDate(),
                e.getSubtotal(),
                e.getTaxTotal(),
                e.getTotal(),
                e.getPaidTotal(),
                e.getStatus(),
                e.getVoidReason(),
                e.getVersion(),
                e.getCreatedAt(),
                e.getCreatedBy(),
                e.getUpdatedAt(),
                e.getUpdatedBy());
    }

    /** Copies the non-null request fields onto the entity (create and partial update). */
    public static void apply(InvoiceRequest r, Invoice e) {
        if (r.customerId() != null) {
            e.setCustomerId(r.customerId());
        }
        if (r.orderId() != null) {
            e.setOrderId(r.orderId());
        }
        if (r.dispatchId() != null) {
            e.setDispatchId(r.dispatchId());
        }
        if (r.issueDate() != null) {
            e.setIssueDate(r.issueDate());
        }
        if (r.dueDate() != null) {
            e.setDueDate(r.dueDate());
        }
        if (r.subtotal() != null) {
            e.setSubtotal(r.subtotal());
        }
        if (r.taxTotal() != null) {
            e.setTaxTotal(r.taxTotal());
        }
        if (r.total() != null) {
            e.setTotal(r.total());
        }
        if (r.voidReason() != null) {
            e.setVoidReason(r.voidReason());
        }
    }
}
