package lk.timbertrack.finance.fr46_costing.service;

import lk.timbertrack.finance.fr46_costing.api.dto.CostRateRequest;
import lk.timbertrack.finance.fr46_costing.api.dto.CostRateResponse;
import lk.timbertrack.finance.fr46_costing.domain.CostRate;

/** Plain Java mapping between CostRate and its DTOs. Add a field here when you add a column. */
public final class CostRateMapper {

    private CostRateMapper() {
    }

    public static CostRateResponse toResponse(CostRate e) {
        return new CostRateResponse(
                e.getId(),
                e.getRateType(),
                e.getValue(),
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
    public static void apply(CostRateRequest r, CostRate e) {
        if (r.rateType() != null) {
            e.setRateType(r.rateType());
        }
        if (r.value() != null) {
            e.setValue(r.value());
        }
        if (r.effectiveFrom() != null) {
            e.setEffectiveFrom(r.effectiveFrom());
        }
    }
}
