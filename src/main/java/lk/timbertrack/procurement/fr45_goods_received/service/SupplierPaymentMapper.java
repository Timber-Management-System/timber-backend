package lk.timbertrack.procurement.fr45_goods_received.service;

import lk.timbertrack.procurement.fr45_goods_received.api.dto.SupplierPaymentRequest;
import lk.timbertrack.procurement.fr45_goods_received.api.dto.SupplierPaymentResponse;
import lk.timbertrack.procurement.fr45_goods_received.domain.SupplierPayment;

public final class SupplierPaymentMapper {

    private SupplierPaymentMapper() {
    }

    public static SupplierPaymentResponse toResponse(SupplierPayment e) {
        return new SupplierPaymentResponse(
                e.getId(), e.getPaymentRef(), e.getSupplierId(), e.getPoId(),
                e.getPaymentDate(), e.getAmountLkr(), e.getPaymentMethod(),
                e.getStatus(), e.getTransactionReference(), e.getNotes(),
                e.getVersion(), e.getCreatedAt(), e.getCreatedBy(),
                e.getUpdatedAt(), e.getUpdatedBy());
    }

    public static void apply(SupplierPaymentRequest r, SupplierPayment e) {
        if (r.supplierId() != null) e.setSupplierId(r.supplierId());
        if (r.poId() != null) e.setPoId(r.poId());
        if (r.paymentDate() != null) e.setPaymentDate(r.paymentDate());
        if (r.amountLkr() != null) e.setAmountLkr(r.amountLkr());
        if (r.paymentMethod() != null) e.setPaymentMethod(r.paymentMethod());
        if (r.status() != null) e.setStatus(r.status());
        if (r.transactionReference() != null) e.setTransactionReference(r.transactionReference());
        if (r.notes() != null) e.setNotes(r.notes());
    }
}
