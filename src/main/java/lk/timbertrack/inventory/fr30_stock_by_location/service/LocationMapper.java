package lk.timbertrack.inventory.fr30_stock_by_location.service;

import lk.timbertrack.inventory.fr30_stock_by_location.api.dto.LocationRequest;
import lk.timbertrack.inventory.fr30_stock_by_location.api.dto.LocationResponse;
import lk.timbertrack.inventory.fr30_stock_by_location.domain.Location;

/** Plain Java mapping between Location and its DTOs. Add a field here when you add a column. */
public final class LocationMapper {

    private LocationMapper() {
    }

    public static LocationResponse toResponse(Location e) {
        return new LocationResponse(
                e.getId(),
                e.getCode(),
                e.getName(),
                e.getType(),
                e.getParentId(),
                e.getActive(),
                e.getCapacityM3(),
                e.getVersion(),
                e.getCreatedAt(),
                e.getCreatedBy(),
                e.getUpdatedAt(),
                e.getUpdatedBy());
    }

    /** Copies the non-null request fields onto the entity (create and partial update). */
    public static void apply(LocationRequest r, Location e) {
        if (r.code() != null) {
            e.setCode(r.code());
        }
        if (r.name() != null) {
            e.setName(r.name());
        }
        if (r.type() != null) {
            e.setType(r.type());
        }
        if (r.parentId() != null) {
            e.setParentId(r.parentId() == 0 ? null : r.parentId());
        }
        if (r.capacityM3() != null) {
            e.setCapacityM3(r.capacityM3().signum() == 0 ? null : r.capacityM3());
        }
        if (r.active() != null) {
            e.setActive(r.active());
        }
    }
}
