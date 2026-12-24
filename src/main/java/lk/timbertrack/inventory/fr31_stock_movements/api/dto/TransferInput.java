package lk.timbertrack.inventory.fr31_stock_movements.api.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

/** Move stock of one item to another location. */
public record TransferInput(@NotNull Long itemId, @NotNull Long toLocationId,
        @NotNull @DecimalMin("0.001") @Digits(integer = 9, fraction = 3) BigDecimal quantityM3,
        @NotBlank @Size(max = 500) String reason) {
}
