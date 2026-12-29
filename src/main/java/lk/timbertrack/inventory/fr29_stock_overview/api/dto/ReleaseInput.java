package lk.timbertrack.inventory.fr29_stock_overview.api.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

public record ReleaseInput(@NotNull @DecimalMin("0.001") @Digits(integer = 9, fraction = 3) BigDecimal quantityM3) {
}
