package lk.timbertrack.finance.fr46_costing.service;

import lk.timbertrack.finance.fr46_costing.api.dto.CostEntryRequest;
import lk.timbertrack.finance.fr46_costing.api.dto.CostEntryResponse;
import lk.timbertrack.finance.fr46_costing.domain.CostEntry;

/** Plain Java mapping between CostEntry and its DTOs. Add a field here when you add a column. */
public final class CostEntryMapper {

    private CostEntryMapper() {
    }

    public static CostEntryResponse toResponse(CostEntry e) {
        return new CostEntryResponse(
                e.getId(),
                e.getSourceType(),
                e.getSourceId(),
                e.getProcessingOrderId(),
                e.getBatchNo(),
                e.getCategory(),
                e.getAmount(),
                e.getCostDate(),
                e.getVersion(),
                e.getCreatedAt(),
                e.getCreatedBy(),
                e.getUpdatedAt(),
                e.getUpdatedBy());
    }

    /** Copies the non-null request fields onto the entity (create and partial update). */
    public static void apply(CostEntryRequest r, CostEntry e) {
        if (r.sourceType() != null) {
            e.setSourceType(r.sourceType());
        }
        if (r.sourceId() != null) {
            e.setSourceId(r.sourceId());
        }
        if (r.processingOrderId() != null) {
            e.setProcessingOrderId(r.processingOrderId());
        }
        if (r.batchNo() != null) {
            e.setBatchNo(r.batchNo());
        }
        if (r.category() != null) {
            e.setCategory(r.category());
        }
        if (r.amount() != null) {
            e.setAmount(r.amount());
        }
        if (r.costDate() != null) {
            e.setCostDate(r.costDate());
        }
    }
}
