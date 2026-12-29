package lk.timbertrack.sales.fr39_invoicing_payments.api.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * A payment received from a customer and how it is spread over their invoices (sequence diagram J). Anything but cash
 * needs a reference. Allocations may leave part of the payment unallocated (kept on the customer's account).
 */
public record PaymentInput(@NotBlank @Size(max = 40) String customerCode, @NotNull LocalDate date,
        @NotNull @DecimalMin(value = "0.01") @DecimalMax("10000000000") @Digits(integer = 12, fraction = 2) BigDecimal amount,
        @NotNull @Pattern(regexp = "CASH|BANK_TRANSFER|CHEQUE|CARD") String method, @Size(max = 80) String reference,
        @Size(max = 50) List<@Valid @NotNull AllocationInput> allocations) {

    public record AllocationInput(@NotBlank String invoiceId,
            @NotNull @DecimalMin("0") @Digits(integer = 12, fraction = 2) BigDecimal amount) {
    }
}
