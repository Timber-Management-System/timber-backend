package lk.timbertrack.site.fr10_site_lot.service;

import lk.timbertrack.site.fr10_site_lot.api.dto.LotRequest;
import lk.timbertrack.site.fr10_site_lot.api.dto.LotResponse;
import lk.timbertrack.site.fr10_site_lot.domain.Lot;

/** Plain Java mapping between Lot and its DTOs. Add a field here when you add a column. */
public final class LotMapper {

    private LotMapper() {
    }

    public static LotResponse toResponse(Lot e) {
        return new LotResponse(
                e.getId(),
                e.getSiteId(),
                e.getLotNo(),
                e.getAreaHa(),
                e.getStatus(),
                e.getVersion(),
                e.getCreatedAt(),
                e.getCreatedBy(),
                e.getUpdatedAt(),
                e.getUpdatedBy());
    }

    /** Copies the non-null request fields onto the entity (create and partial update). */
    public static void apply(LotRequest r, Lot e) {
        if (r.lotNo() != null) {
            e.setLotNo(r.lotNo());
        }
        if (r.areaHa() != null) {
            e.setAreaHa(r.areaHa());
        }
    }
}
