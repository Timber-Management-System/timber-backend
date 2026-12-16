package lk.timbertrack.felling.fr15_work_orders.api.dto;

import java.math.BigDecimal;
import java.time.Instant;

/** A tree on a work order: {@code status} ASSIGNED, FELLED (FR-16) or RELEASED; {@code treeStatus} is the FR-11 status. */
public record WorkOrderTreeView(String id, String treeId, String tagNo, String species, BigDecimal estimatedVolume, String treeStatus,
        String status, Instant addedAt) {
}
