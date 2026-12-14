package lk.timbertrack.sales.fr36_quotations_orders.service;

import lk.timbertrack.sales.fr36_quotations_orders.api.dto.QuotationLineRequest;
import lk.timbertrack.sales.fr36_quotations_orders.api.dto.QuotationLineResponse;
import lk.timbertrack.sales.fr36_quotations_orders.domain.QuotationLine;

/** Plain Java mapping between QuotationLine and its DTOs. Add a field here when you add a column. */
public final class QuotationLineMapper {

    private QuotationLineMapper() {
    }

    public static QuotationLineResponse toResponse(QuotationLine e) {
        return new QuotationLineResponse(
                e.getId(),
                e.getQuotationId(),
                e.getPriceListId(),
                e.getSpeciesId(),
                e.getGrade(),
                e.getSize(),
                e.getQuantityM3(),
                e.getUnitPrice(),
                e.getLineTotal(),
                e.getVersion(),
                e.getCreatedAt(),
                e.getCreatedBy(),
                e.getUpdatedAt(),
                e.getUpdatedBy());
    }

    /** Copies the non-null request fields onto the entity (create and partial update). */
    public static void apply(QuotationLineRequest r, QuotationLine e) {
        if (r.priceListId() != null) {
            e.setPriceListId(r.priceListId());
        }
        if (r.speciesId() != null) {
            e.setSpeciesId(r.speciesId());
        }
        if (r.grade() != null) {
            e.setGrade(r.grade());
        }
        if (r.size() != null) {
            e.setSize(r.size());
        }
        if (r.quantityM3() != null) {
            e.setQuantityM3(r.quantityM3());
        }
        if (r.unitPrice() != null) {
            e.setUnitPrice(r.unitPrice());
        }
        if (r.lineTotal() != null) {
            e.setLineTotal(r.lineTotal());
        }
    }
}
