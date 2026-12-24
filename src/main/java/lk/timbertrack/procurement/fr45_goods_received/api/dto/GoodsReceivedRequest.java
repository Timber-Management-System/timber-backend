package lk.timbertrack.procurement.fr45_goods_received.api.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import lk.timbertrack.core.web.OnCreate;
import lk.timbertrack.core.web.OnUpdate;

/**
 * Body for create (POST) and update (PUT) of procurement.goods_received.
 * PUT changes only the fields that are not null, and needs the current {@code version} (409 VERSION_CONFLICT if stale).
 * Server-filled fields (status, approvals, totals, grn_no, audit columns) are not accepted here.
 */
public record GoodsReceivedRequest(
        Long poId,
        Long supplierId,
        LocalDate receivedOn,
        Long receivedBy,
        @Size(max = 128) String deliveryRef,
        @Size(max = 4000) String notes,
        @NotNull(groups = OnUpdate.class) Long version) {
}
