package lk.timbertrack.inventory.fr31_stock_movements.api.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public record RecordMovementInput(@NotNull Long itemId,
        @NotNull @Pattern(regexp = "RECEIVE|TRANSFER|ISSUE|ADJUST|SCRAP") String type,
        @NotNull @DecimalMin("0.001") @Digits(integer = 9, fraction = 3) BigDecimal quantityM3,
        @Pattern(regexp = "increase|decrease") String direction, @Size(max = 64) String toLocation, @Size(max = 500) String reason,
        @Size(max = 64) String reference) {
}
