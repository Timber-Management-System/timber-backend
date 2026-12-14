package lk.timbertrack.site.fr10_site_lot.service;

import lk.timbertrack.site.fr10_site_lot.api.dto.SiteRequest;
import lk.timbertrack.site.fr10_site_lot.api.dto.SiteResponse;
import lk.timbertrack.site.fr10_site_lot.domain.Site;

/** Plain Java mapping between Site and its DTOs. Add a field here when you add a column. */
public final class SiteMapper {

    private SiteMapper() {
    }

    public static SiteResponse toResponse(Site e) {
        return new SiteResponse(
                e.getId(),
                e.getSiteCode(),
                e.getName(),
                e.getDistrict(),
                e.getGnDivision(),
                e.getOwnership(),
                e.getAreaHa(),
                e.getBoundary(),
                e.getLatitude(),
                e.getLongitude(),
                e.getStatus(),
                e.getVersion(),
                e.getCreatedAt(),
                e.getCreatedBy(),
                e.getUpdatedAt(),
                e.getUpdatedBy());
    }

    /** Copies the non-null request fields onto the entity (create and partial update). */
    public static void apply(SiteRequest r, Site e) {
        if (r.siteCode() != null) {
            e.setSiteCode(r.siteCode());
        }
        if (r.name() != null) {
            e.setName(r.name());
        }
        if (r.district() != null) {
            e.setDistrict(r.district());
        }
        if (r.gnDivision() != null) {
            e.setGnDivision(r.gnDivision());
        }
        if (r.ownership() != null) {
            e.setOwnership(r.ownership());
        }
        if (r.areaHa() != null) {
            e.setAreaHa(r.areaHa());
        }
        if (r.boundary() != null) {
            e.setBoundary(r.boundary());
        }
        if (r.latitude() != null) {
            e.setLatitude(r.latitude());
        }
        if (r.longitude() != null) {
            e.setLongitude(r.longitude());
        }
    }
}
