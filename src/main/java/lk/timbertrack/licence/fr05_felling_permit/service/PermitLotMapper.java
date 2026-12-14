package lk.timbertrack.licence.fr05_felling_permit.service;

import lk.timbertrack.licence.fr05_felling_permit.api.dto.PermitLotRequest;
import lk.timbertrack.licence.fr05_felling_permit.api.dto.PermitLotResponse;
import lk.timbertrack.licence.fr05_felling_permit.domain.PermitLot;

/** Plain Java mapping between PermitLot and its DTOs. Add a field here when you add a column. */
public final class PermitLotMapper {

    private PermitLotMapper() {
    }

    public static PermitLotResponse toResponse(PermitLot e) {
        return new PermitLotResponse(
                e.getId(),
                e.getPermitId(),
                e.getLotId(),
                e.getAreaHa(),
                e.getVersion(),
                e.getCreatedAt(),
                e.getCreatedBy(),
                e.getUpdatedAt(),
                e.getUpdatedBy());
    }

    /** Copies the non-null request fields onto the entity (create and partial update). */
    public static void apply(PermitLotRequest r, PermitLot e) {
        if (r.lotId() != null) {
            e.setLotId(r.lotId());
        }
        if (r.areaHa() != null) {
            e.setAreaHa(r.areaHa());
        }
    }
}
