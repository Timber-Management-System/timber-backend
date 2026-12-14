package lk.timbertrack.procurement.fr45_goods_received.service;

import lk.timbertrack.procurement.fr45_goods_received.api.dto.GoodsReceivedLineRequest;
import lk.timbertrack.procurement.fr45_goods_received.api.dto.GoodsReceivedLineResponse;
import lk.timbertrack.procurement.fr45_goods_received.domain.GoodsReceivedLine;

/** Plain Java mapping between GoodsReceivedLine and its DTOs. Add a field here when you add a column. */
public final class GoodsReceivedLineMapper {

    private GoodsReceivedLineMapper() {
    }

    public static GoodsReceivedLineResponse toResponse(GoodsReceivedLine e) {
        return new GoodsReceivedLineResponse(
                e.getId(),
                e.getGrnId(),
                e.getPoLineId(),
                e.getQtyReceived(),
                e.getQtyRejected(),
                e.getRejectReason(),
                e.getLocationId(),
                e.getMovementId(),
                e.getVersion(),
                e.getCreatedAt(),
                e.getCreatedBy(),
                e.getUpdatedAt(),
                e.getUpdatedBy());
    }

    /** Copies the non-null request fields onto the entity (create and partial update). */
    public static void apply(GoodsReceivedLineRequest r, GoodsReceivedLine e) {
        if (r.poLineId() != null) {
            e.setPoLineId(r.poLineId());
        }
        if (r.qtyReceived() != null) {
            e.setQtyReceived(r.qtyReceived());
        }
        if (r.qtyRejected() != null) {
            e.setQtyRejected(r.qtyRejected());
        }
        if (r.rejectReason() != null) {
            e.setRejectReason(r.rejectReason());
        }
        if (r.locationId() != null) {
            e.setLocationId(r.locationId());
        }
        if (r.movementId() != null) {
            e.setMovementId(r.movementId());
        }
    }
}
