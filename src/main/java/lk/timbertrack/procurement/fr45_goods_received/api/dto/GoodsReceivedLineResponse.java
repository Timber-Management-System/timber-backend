package lk.timbertrack.procurement.fr45_goods_received.api.dto;

import java.math.BigDecimal;
import java.time.Instant;

/** What the API returns for one procurement.goods_received_lines row. Secret columns are never included. */
public record GoodsReceivedLineResponse(
        Long id,
        Long grnId,
        Long poLineId,
        BigDecimal qtyReceived,
        BigDecimal qtyRejected,
        String rejectReason,
        Long locationId,
        Long movementId,
        Long version,
        Instant createdAt,
        Long createdBy,
        Instant updatedAt,
        Long updatedBy) {
}
