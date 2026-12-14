package lk.timbertrack.transport.fr23_vehicles_drivers.service;

import lk.timbertrack.transport.fr23_vehicles_drivers.api.dto.VehicleRequest;
import lk.timbertrack.transport.fr23_vehicles_drivers.api.dto.VehicleResponse;
import lk.timbertrack.transport.fr23_vehicles_drivers.domain.Vehicle;

/** Plain Java mapping between Vehicle and its DTOs. Add a field here when you add a column. */
public final class VehicleMapper {

    private VehicleMapper() {
    }

    public static VehicleResponse toResponse(Vehicle e) {
        return new VehicleResponse(
                e.getId(),
                e.getRegNo(),
                e.getType(),
                e.getCapacityM3(),
                e.getOwnership(),
                e.getInsuranceExpires(),
                e.getRevenueLicExpires(),
                e.getStatus(),
                e.getVersion(),
                e.getCreatedAt(),
                e.getCreatedBy(),
                e.getUpdatedAt(),
                e.getUpdatedBy());
    }

    /** Copies the non-null request fields onto the entity (create and partial update). */
    public static void apply(VehicleRequest r, Vehicle e) {
        if (r.regNo() != null) {
            e.setRegNo(r.regNo());
        }
        if (r.type() != null) {
            e.setType(r.type());
        }
        if (r.capacityM3() != null) {
            e.setCapacityM3(r.capacityM3());
        }
        if (r.ownership() != null) {
            e.setOwnership(r.ownership());
        }
        if (r.insuranceExpires() != null) {
            e.setInsuranceExpires(r.insuranceExpires());
        }
        if (r.revenueLicExpires() != null) {
            e.setRevenueLicExpires(r.revenueLicExpires());
        }
    }
}
