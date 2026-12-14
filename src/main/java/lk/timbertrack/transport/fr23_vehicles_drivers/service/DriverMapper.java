package lk.timbertrack.transport.fr23_vehicles_drivers.service;

import lk.timbertrack.transport.fr23_vehicles_drivers.api.dto.DriverRequest;
import lk.timbertrack.transport.fr23_vehicles_drivers.api.dto.DriverResponse;
import lk.timbertrack.transport.fr23_vehicles_drivers.domain.Driver;

/** Plain Java mapping between Driver and its DTOs. Add a field here when you add a column. */
public final class DriverMapper {

    private DriverMapper() {
    }

    public static DriverResponse toResponse(Driver e) {
        return new DriverResponse(
                e.getId(),
                e.getDriverCode(),
                e.getFullName(),
                e.getLicenceNo(),
                e.getLicenceExpires(),
                e.getPhone(),
                e.getUserId(),
                e.getStatus(),
                e.getVersion(),
                e.getCreatedAt(),
                e.getCreatedBy(),
                e.getUpdatedAt(),
                e.getUpdatedBy());
    }

    /** Copies the non-null request fields onto the entity (create and partial update). */
    public static void apply(DriverRequest r, Driver e) {
        if (r.driverCode() != null) {
            e.setDriverCode(r.driverCode());
        }
        if (r.fullName() != null) {
            e.setFullName(r.fullName());
        }
        if (r.licenceNo() != null) {
            e.setLicenceNo(r.licenceNo());
        }
        if (r.licenceExpires() != null) {
            e.setLicenceExpires(r.licenceExpires());
        }
        if (r.phone() != null) {
            e.setPhone(r.phone());
        }
        if (r.userId() != null) {
            e.setUserId(r.userId());
        }
    }
}
