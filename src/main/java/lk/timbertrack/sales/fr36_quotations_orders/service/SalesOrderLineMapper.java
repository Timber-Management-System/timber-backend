package lk.timbertrack.sales.fr36_quotations_orders.service;

import lk.timbertrack.sales.fr36_quotations_orders.api.dto.SalesOrderLineRequest;
import lk.timbertrack.sales.fr36_quotations_orders.api.dto.SalesOrderLineResponse;
import lk.timbertrack.sales.fr36_quotations_orders.domain.SalesOrderLine;

/** Plain Java mapping between SalesOrderLine and its DTOs. Add a field here when you add a column. */
public final class SalesOrderLineMapper {

    private SalesOrderLineMapper() {
    }

    public static SalesOrderLineResponse toResponse(SalesOrderLine e) {
        return new SalesOrderLineResponse(
                e.getId(),
                e.getOrderId(),
                e.getSpeciesId(),
                e.getGrade(),
                e.getSize(),
                e.getQuantityM3(),
                e.getUnitPrice(),
                e.getDispatchedM3(),
                e.getReservationId(),
                e.getVersion(),
                e.getCreatedAt(),
                e.getCreatedBy(),
                e.getUpdatedAt(),
                e.getUpdatedBy());
    }

    /** Copies the non-null request fields onto the entity (create and partial update). */
    public static void apply(SalesOrderLineRequest r, SalesOrderLine e) {
        if (r.speciesId() != null) {
            e.setSpeciesId(r.speciesId());
        }
        if (r.grade() != null) {
            e.setGrade(r.grade());
        }
        if (r.size() != null) {
            e.setSize(r.size());
        }
        if (r.quantityM3() != null) {
            e.setQuantityM3(r.quantityM3());
        }
        if (r.unitPrice() != null) {
            e.setUnitPrice(r.unitPrice());
        }
        if (r.reservationId() != null) {
            e.setReservationId(r.reservationId());
        }
    }
}
