package lk.timbertrack.sales.fr36_quotations_orders.service;

import lk.timbertrack.sales.fr36_quotations_orders.api.dto.QuotationRequest;
import lk.timbertrack.sales.fr36_quotations_orders.api.dto.QuotationResponse;
import lk.timbertrack.sales.fr36_quotations_orders.domain.Quotation;

/** Plain Java mapping between Quotation and its DTOs. Add a field here when you add a column. */
public final class QuotationMapper {

    private QuotationMapper() {
    }

    public static QuotationResponse toResponse(Quotation e) {
        return new QuotationResponse(
                e.getId(),
                e.getQuoteNo(),
                e.getCustomerId(),
                e.getQuoteDate(),
                e.getValidUntil(),
                e.getDiscountPct(),
                e.getTotalLkr(),
                e.getStatus(),
                e.getApprovedBy(),
                e.getVersion(),
                e.getCreatedAt(),
                e.getCreatedBy(),
                e.getUpdatedAt(),
                e.getUpdatedBy());
    }

    /** Copies the non-null request fields onto the entity (create and partial update). */
    public static void apply(QuotationRequest r, Quotation e) {
        if (r.customerId() != null) {
            e.setCustomerId(r.customerId());
        }
        if (r.quoteDate() != null) {
            e.setQuoteDate(r.quoteDate());
        }
        if (r.validUntil() != null) {
            e.setValidUntil(r.validUntil());
        }
        if (r.discountPct() != null) {
            e.setDiscountPct(r.discountPct());
        }
        if (r.totalLkr() != null) {
            e.setTotalLkr(r.totalLkr());
        }
    }
}
