package lk.timbertrack.sales.fr37_pricing.service;

import lk.timbertrack.sales.fr37_pricing.api.dto.PriceListRequest;
import lk.timbertrack.sales.fr37_pricing.api.dto.PriceListResponse;
import lk.timbertrack.sales.fr37_pricing.domain.PriceList;

/** Plain Java mapping between PriceList and its DTOs. Add a field here when you add a column. */
public final class PriceListMapper {

    private PriceListMapper() {
    }

    public static PriceListResponse toResponse(PriceList e) {
        return new PriceListResponse(
                e.getId(),
                e.getSpeciesId(),
                e.getGrade(),
                e.getSize(),
                e.getPricePerM3(),
                e.getMaxDiscountPct(),
                e.getEffectiveFrom(),
                e.getStatus(),
                e.getApprovedBy(),
                e.getVersion(),
                e.getCreatedAt(),
                e.getCreatedBy(),
                e.getUpdatedAt(),
                e.getUpdatedBy());
    }

    /** Copies the non-null request fields onto the entity (create and partial update). */
    public static void apply(PriceListRequest r, PriceList e) {
        if (r.speciesId() != null) {
            e.setSpeciesId(r.speciesId());
        }
        if (r.grade() != null) {
            e.setGrade(r.grade());
        }
        if (r.size() != null) {
            e.setSize(r.size());
        }
        if (r.pricePerM3() != null) {
            e.setPricePerM3(r.pricePerM3());
        }
        if (r.maxDiscountPct() != null) {
            e.setMaxDiscountPct(r.maxDiscountPct());
        }
        if (r.effectiveFrom() != null) {
            e.setEffectiveFrom(r.effectiveFrom());
        }
    }
}
