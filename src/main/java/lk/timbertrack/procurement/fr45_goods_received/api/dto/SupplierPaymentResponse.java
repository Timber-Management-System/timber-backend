package lk.timbertrack.procurement.fr45_goods_received.api.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

public record SupplierPaymentResponse(
        Long id,
        String paymentRef,
        Long supplierId,
        Long poId,
        LocalDate paymentDate,
        BigDecimal amountLkr,
        String paymentMethod,
        String status,
        String transactionReference,
        String notes,
        Long version,
        Instant createdAt,
        Long createdBy,
        Instant updatedAt,
        Long updatedBy) {
}
