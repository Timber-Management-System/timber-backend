package lk.timbertrack.finance.fr49_profitability.service;

import lk.timbertrack.finance.fr49_profitability.api.dto.MarginSettingRequest;
import lk.timbertrack.finance.fr49_profitability.api.dto.MarginSettingResponse;
import lk.timbertrack.finance.fr49_profitability.domain.MarginSetting;

/** Plain Java mapping between MarginSetting and its DTOs. Add a field here when you add a column. */
public final class MarginSettingMapper {

    private MarginSettingMapper() {
    }

    public static MarginSettingResponse toResponse(MarginSetting e) {
        return new MarginSettingResponse(
                e.getId(),
                e.getTargetMarginPct(),
                e.getWarningMarginPct(),
                e.getEffectiveFrom(),
                e.getVersion(),
                e.getCreatedAt(),
                e.getCreatedBy(),
                e.getUpdatedAt(),
                e.getUpdatedBy());
    }

    /** Copies the non-null request fields onto the entity (create and partial update). */
    public static void apply(MarginSettingRequest r, MarginSetting e) {
        if (r.targetMarginPct() != null) {
            e.setTargetMarginPct(r.targetMarginPct());
        }
        if (r.warningMarginPct() != null) {
            e.setWarningMarginPct(r.warningMarginPct());
        }
        if (r.effectiveFrom() != null) {
            e.setEffectiveFrom(r.effectiveFrom());
        }
    }
}
