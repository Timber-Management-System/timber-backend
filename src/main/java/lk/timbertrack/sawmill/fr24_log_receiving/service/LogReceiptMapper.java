package lk.timbertrack.sawmill.fr24_log_receiving.service;

import lk.timbertrack.sawmill.fr24_log_receiving.api.dto.LogReceiptRequest;
import lk.timbertrack.sawmill.fr24_log_receiving.api.dto.LogReceiptResponse;
import lk.timbertrack.sawmill.fr24_log_receiving.domain.LogReceipt;

/** Plain Java mapping between LogReceipt and its DTOs. Add a field here when you add a column. */
public final class LogReceiptMapper {

    private LogReceiptMapper() {
    }

    public static LogReceiptResponse toResponse(LogReceipt e) {
        return new LogReceiptResponse(
                e.getId(),
                e.getReceiptNo(),
                e.getTripId(),
                e.getYardLocationId(),
                e.getReceivedAt(),
                e.getReceivedBy(),
                e.getTotalLogs(),
                e.getTotalM3(),
                e.getStatus(),
                e.getVersion(),
                e.getCreatedAt(),
                e.getCreatedBy(),
                e.getUpdatedAt(),
                e.getUpdatedBy());
    }

    /** Copies the non-null request fields onto the entity (create and partial update). */
    public static void apply(LogReceiptRequest r, LogReceipt e) {
        if (r.tripId() != null) {
            e.setTripId(r.tripId());
        }
        if (r.yardLocationId() != null) {
            e.setYardLocationId(r.yardLocationId());
        }
        if (r.receivedAt() != null) {
            e.setReceivedAt(r.receivedAt());
        }
        if (r.receivedBy() != null) {
            e.setReceivedBy(r.receivedBy());
        }
        if (r.totalLogs() != null) {
            e.setTotalLogs(r.totalLogs());
        }
        if (r.totalM3() != null) {
            e.setTotalM3(r.totalM3());
        }
    }
}
