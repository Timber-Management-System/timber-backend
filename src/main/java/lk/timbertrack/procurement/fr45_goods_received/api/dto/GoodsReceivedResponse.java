package lk.timbertrack.procurement.fr45_goods_received.api.dto;

import java.time.Instant;
import java.time.LocalDate;

/** What the API returns for one procurement.goods_received row. Secret columns are never included. */
public record GoodsReceivedResponse(
        Long id,
        String grnNo,
        Long poId,
        Long supplierId,
        LocalDate receivedOn,
        Long receivedBy,
        String status,
        String deliveryRef,
        String notes,
        Long version,
        Instant createdAt,
        Long createdBy,
        Instant updatedAt,
        Long updatedBy) {
}
