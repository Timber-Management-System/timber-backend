package lk.timbertrack.admin.fr57_master_data.service;

import lk.timbertrack.admin.fr57_master_data.api.dto.VolumeSettingRequest;
import lk.timbertrack.admin.fr57_master_data.api.dto.VolumeSettingResponse;
import lk.timbertrack.admin.fr57_master_data.domain.VolumeSetting;

/** Plain Java mapping between VolumeSetting and its DTOs. Add a field here when you add a column. */
public final class VolumeSettingMapper {

    private VolumeSettingMapper() {
    }

    public static VolumeSettingResponse toResponse(VolumeSetting e) {
        return new VolumeSettingResponse(
                e.getId(),
                e.getFormula(),
                e.getBarkAllowancePct(),
                e.getRoundingScale(),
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
    public static void apply(VolumeSettingRequest r, VolumeSetting e) {
        if (r.formula() != null) {
            e.setFormula(r.formula());
        }
        if (r.barkAllowancePct() != null) {
            e.setBarkAllowancePct(r.barkAllowancePct());
        }
        if (r.roundingScale() != null) {
            e.setRoundingScale(r.roundingScale());
        }
        if (r.effectiveFrom() != null) {
            e.setEffectiveFrom(r.effectiveFrom());
        }
    }
}
