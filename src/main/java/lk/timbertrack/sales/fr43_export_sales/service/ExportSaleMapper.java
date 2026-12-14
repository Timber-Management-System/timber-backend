package lk.timbertrack.sales.fr43_export_sales.service;

import lk.timbertrack.sales.fr43_export_sales.api.dto.ExportSaleRequest;
import lk.timbertrack.sales.fr43_export_sales.api.dto.ExportSaleResponse;
import lk.timbertrack.sales.fr43_export_sales.domain.ExportSale;

/** Plain Java mapping between ExportSale and its DTOs. Add a field here when you add a column. */
public final class ExportSaleMapper {

    private ExportSaleMapper() {
    }

    public static ExportSaleResponse toResponse(ExportSale e) {
        return new ExportSaleResponse(
                e.getId(),
                e.getReference(),
                e.getOrderId(),
                e.getCustomerId(),
                e.getDestination(),
                e.getIncoterm(),
                e.getCurrency(),
                e.getTotalValue(),
                e.getContainerNo(),
                e.getEtd(),
                e.getStatus(),
                e.getDocStatus(),
                e.getVersion(),
                e.getCreatedAt(),
                e.getCreatedBy(),
                e.getUpdatedAt(),
                e.getUpdatedBy());
    }

    /** Copies the non-null request fields onto the entity (create and partial update). */
    public static void apply(ExportSaleRequest r, ExportSale e) {
        if (r.orderId() != null) {
            e.setOrderId(r.orderId());
        }
        if (r.customerId() != null) {
            e.setCustomerId(r.customerId());
        }
        if (r.destination() != null) {
            e.setDestination(r.destination());
        }
        if (r.incoterm() != null) {
            e.setIncoterm(r.incoterm());
        }
        if (r.currency() != null) {
            e.setCurrency(r.currency());
        }
        if (r.totalValue() != null) {
            e.setTotalValue(r.totalValue());
        }
        if (r.containerNo() != null) {
            e.setContainerNo(r.containerNo());
        }
        if (r.etd() != null) {
            e.setEtd(r.etd());
        }
        if (r.docStatus() != null) {
            e.setDocStatus(r.docStatus());
        }
    }
}
