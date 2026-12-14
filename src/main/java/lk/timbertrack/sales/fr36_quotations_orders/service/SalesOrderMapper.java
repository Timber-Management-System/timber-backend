package lk.timbertrack.sales.fr36_quotations_orders.service;

import lk.timbertrack.sales.fr36_quotations_orders.api.dto.SalesOrderRequest;
import lk.timbertrack.sales.fr36_quotations_orders.api.dto.SalesOrderResponse;
import lk.timbertrack.sales.fr36_quotations_orders.domain.SalesOrder;

/** Plain Java mapping between SalesOrder and its DTOs. Add a field here when you add a column. */
public final class SalesOrderMapper {

    private SalesOrderMapper() {
    }

    public static SalesOrderResponse toResponse(SalesOrder e) {
        return new SalesOrderResponse(
                e.getId(),
                e.getOrderNo(),
                e.getCustomerId(),
                e.getQuotationId(),
                e.getOrderDate(),
                e.getExpectedDate(),
                e.getAmountLkr(),
                e.getStatus(),
                e.getCancelReason(),
                e.getVersion(),
                e.getCreatedAt(),
                e.getCreatedBy(),
                e.getUpdatedAt(),
                e.getUpdatedBy());
    }

    /** Copies the non-null request fields onto the entity (create and partial update). */
    public static void apply(SalesOrderRequest r, SalesOrder e) {
        if (r.customerId() != null) {
            e.setCustomerId(r.customerId());
        }
        if (r.quotationId() != null) {
            e.setQuotationId(r.quotationId());
        }
        if (r.orderDate() != null) {
            e.setOrderDate(r.orderDate());
        }
        if (r.expectedDate() != null) {
            e.setExpectedDate(r.expectedDate());
        }
        if (r.amountLkr() != null) {
            e.setAmountLkr(r.amountLkr());
        }
        if (r.cancelReason() != null) {
            e.setCancelReason(r.cancelReason());
        }
    }
}
