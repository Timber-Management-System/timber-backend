package lk.timbertrack.felling.fr15_work_orders.api.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/**
 * One work order as S-04.1 shows it. {@code permitId} is the permit number copied from the lot when the order was
 * saved; {@code assignedTrees} counts trees on the order that are not released.
 */
public record WorkOrderView(
        String id,
        String workOrderId,
        LocalDate scheduledDate,
        String siteLotId,
        String siteLot,
        String permitId,
        BigDecimal latitude,
        BigDecimal longitude,
        String teamId,
        String teamName,
        String teamLeader,
        String coordinator,
        List<String> equipment,
        int targetTrees,
        int assignedTrees,
        String notes,
        String status,
        String cancelReason,
        String createdBy,
        Instant createdAt,
        List<Event> history,
        long version) {

    /** action: CREATED, UPDATED, STARTED, COMPLETED or CANCELLED. */
    public record Event(String action, String by, Instant at, String note) {
    }
}
