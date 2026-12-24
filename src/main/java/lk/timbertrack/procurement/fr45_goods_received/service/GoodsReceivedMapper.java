package lk.timbertrack.procurement.fr45_goods_received.service;

import lk.timbertrack.procurement.fr45_goods_received.api.dto.GoodsReceivedRequest;
import lk.timbertrack.procurement.fr45_goods_received.api.dto.GoodsReceivedResponse;
import lk.timbertrack.procurement.fr45_goods_received.domain.GoodsReceived;

/** Plain Java mapping between GoodsReceived and its DTOs. Add a field here when you add a column. */
public final class GoodsReceivedMapper {

    private GoodsReceivedMapper() {
    }

    public static GoodsReceivedResponse toResponse(GoodsReceived e) {
        return new GoodsReceivedResponse(
                e.getId(),
                e.getGrnNo(),
                e.getPoId(),
                e.getSupplierId(),
                e.getReceivedOn(),
                e.getReceivedBy(),
                e.getStatus(),
                e.getDeliveryRef(),
                e.getNotes(),
                e.getVersion(),
                e.getCreatedAt(),
                e.getCreatedBy(),
                e.getUpdatedAt(),
                e.getUpdatedBy());
    }

    /** Copies the non-null request fields onto the entity (create and partial update). */
    public static void apply(GoodsReceivedRequest r, GoodsReceived e) {
        if (r.poId() != null) {
            e.setPoId(r.poId());
        }
        if (r.supplierId() != null) {
            e.setSupplierId(r.supplierId());
        }
        if (r.receivedOn() != null) {
            e.setReceivedOn(r.receivedOn());
        }
        if (r.receivedBy() != null) {
            e.setReceivedBy(r.receivedBy());
        }
        if (r.deliveryRef() != null) {
            e.setDeliveryRef(r.deliveryRef());
        }
        if (r.notes() != null) {
            e.setNotes(r.notes());
        }
    }
}
