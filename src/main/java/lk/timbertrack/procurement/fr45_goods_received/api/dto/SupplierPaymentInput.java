package lk.timbertrack.procurement.fr45_goods_received.api.dto;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;

/** Body of POST /procurement/supplier-payments. */
public record SupplierPaymentInput(
        @NotNull Long supplierId,
        Long poId,
        @NotNull LocalDate paidOn,
        @NotNull @Positive @Digits(integer = 12, fraction = 2) BigDecimal amount,
        @NotBlank @Size(max = 64) String method,
        @Size(max = 128) String reference,
        @Size(max = 4000) String notes,
        @NotBlank @Pattern(regexp = "PENDING|PAID") String status) {
}
