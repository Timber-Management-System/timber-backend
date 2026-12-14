package lk.timbertrack.sales.fr38_dispatch.service;

import lk.timbertrack.sales.fr38_dispatch.api.dto.DispatchRequest;
import lk.timbertrack.sales.fr38_dispatch.api.dto.DispatchResponse;
import lk.timbertrack.sales.fr38_dispatch.domain.Dispatch;

/** Plain Java mapping between Dispatch and its DTOs. Add a field here when you add a column. */
public final class DispatchMapper {

    private DispatchMapper() {
    }

    public static DispatchResponse toResponse(Dispatch e) {
        return new DispatchResponse(
                e.getId(),
                e.getDispatchNo(),
                e.getOrderId(),
                e.getDispatchDate(),
                e.getVehicleId(),
                e.getDriverName(),
                e.getStatus(),
                e.getReceivedBy(),
                e.getDeliveredAt(),
                e.getVersion(),
                e.getCreatedAt(),
                e.getCreatedBy(),
                e.getUpdatedAt(),
                e.getUpdatedBy());
    }

    /** Copies the non-null request fields onto the entity (create and partial update). */
    public static void apply(DispatchRequest r, Dispatch e) {
        if (r.orderId() != null) {
            e.setOrderId(r.orderId());
        }
        if (r.dispatchDate() != null) {
            e.setDispatchDate(r.dispatchDate());
        }
        if (r.vehicleId() != null) {
            e.setVehicleId(r.vehicleId());
        }
        if (r.driverName() != null) {
            e.setDriverName(r.driverName());
        }
        if (r.receivedBy() != null) {
            e.setReceivedBy(r.receivedBy());
        }
        if (r.deliveredAt() != null) {
            e.setDeliveredAt(r.deliveredAt());
        }
    }
}
