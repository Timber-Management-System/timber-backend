package lk.timbertrack.licence.fr08_transport_permit.service;

import lk.timbertrack.licence.fr08_transport_permit.api.dto.TransportPermitRequest;
import lk.timbertrack.licence.fr08_transport_permit.api.dto.TransportPermitResponse;
import lk.timbertrack.licence.fr08_transport_permit.domain.TransportPermit;

/** Plain Java mapping between TransportPermit and its DTOs. Add a field here when you add a column. */
public final class TransportPermitMapper {

    private TransportPermitMapper() {
    }

    public static TransportPermitResponse toResponse(TransportPermit e) {
        return new TransportPermitResponse(
                e.getId(),
                e.getPermitNo(),
                e.getFellingPermitId(),
                e.getVehicleId(),
                e.getValidFrom(),
                e.getValidTo(),
                e.getMaxM3(),
                e.getMaxLogs(),
                e.getRoute(),
                e.getStatus(),
                e.getVersion(),
                e.getCreatedAt(),
                e.getCreatedBy(),
                e.getUpdatedAt(),
                e.getUpdatedBy());
    }

    /** Copies the non-null request fields onto the entity (create and partial update). */
    public static void apply(TransportPermitRequest r, TransportPermit e) {
        if (r.permitNo() != null) {
            e.setPermitNo(r.permitNo());
        }
        if (r.fellingPermitId() != null) {
            e.setFellingPermitId(r.fellingPermitId());
        }
        if (r.vehicleId() != null) {
            e.setVehicleId(r.vehicleId());
        }
        if (r.validFrom() != null) {
            e.setValidFrom(r.validFrom());
        }
        if (r.validTo() != null) {
            e.setValidTo(r.validTo());
        }
        if (r.maxM3() != null) {
            e.setMaxM3(r.maxM3());
        }
        if (r.maxLogs() != null) {
            e.setMaxLogs(r.maxLogs());
        }
        if (r.route() != null) {
            e.setRoute(r.route());
        }
    }
}
