package lk.timbertrack.transport.fr20_trips.api.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/**
 * One trip as the FR-20 trips page shows it (frontend Trip): vehicle, driver, origin site and destination by name,
 * the transport permit number, the logs on board and the delivery note made on dispatch.
 * status: PLANNED, IN_TRANSIT, DELIVERED, DISCREPANCY or CANCELLED. receivedCount is set once the trip has arrived.
 */
public record TripView(
        String id,
        String tripCode,
        String vehicleId,
        String vehicleNo,
        String driverId,
        String driverName,
        String originSite,
        String destinationMill,
        String permitRef,
        List<TripLogView> logs,
        Integer receivedCount,
        BigDecimal volumeM3,
        Instant departedAt,
        String status,
        String deliveryNoteNo,
        Instant createdAt,
        Instant updatedAt) {

    /** One log on a trip (or free to load). fellingPermitValid = its felling permit is ACTIVE and not expired. */
    public record TripLogView(String logId, String treeId, String fellingPermitRef, boolean fellingPermitValid, String species,
            BigDecimal lengthM, BigDecimal volumeM3) {
    }
}
