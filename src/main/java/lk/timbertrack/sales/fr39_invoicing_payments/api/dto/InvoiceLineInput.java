package lk.timbertrack.sales.fr39_invoicing_payments.api.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

/** One invoice line. The unit price is per m³ and excludes VAT. */
public record InvoiceLineInput(@NotBlank @Size(max = 200) String description, @Size(max = 80) String species, @Size(max = 20) String grade,
        @NotNull @DecimalMin(value = "0.001") @DecimalMax("100000") @Digits(integer = 9, fraction = 3) BigDecimal quantityM3,
        @NotNull @DecimalMin("0") @DecimalMax("100000000") @Digits(integer = 12, fraction = 2) BigDecimal unitPrice) {
}
