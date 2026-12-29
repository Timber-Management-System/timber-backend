package lk.timbertrack.procurement.fr45_goods_received.api.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

/** One supplier payment, with the supplier name and PO number the screens show. */
public record SupplierPaymentView(Long id, String paymentNo, Long supplierId, String supplierName, Long poId, String poNo,
        LocalDate paidOn, BigDecimal amount, String method, String reference, String notes, String status, long version) {
}
