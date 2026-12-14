package lk.timbertrack.procurement.fr45_goods_received.api.dto;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import lk.timbertrack.core.web.OnCreate;

/**
 * Body for adding one procurement.goods_received_lines row under its parent. The parent id comes from the URL.
 */
public record GoodsReceivedLineRequest(
        Long poLineId,
        @Digits(integer = 9, fraction = 3) @PositiveOrZero BigDecimal qtyReceived,
        @Digits(integer = 9, fraction = 3) @PositiveOrZero BigDecimal qtyRejected,
        @Size(max = 4000) String rejectReason,
        Long locationId,
        Long movementId) {
}
