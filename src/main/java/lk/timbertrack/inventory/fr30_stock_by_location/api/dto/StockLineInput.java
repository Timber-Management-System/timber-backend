package lk.timbertrack.inventory.fr30_stock_by_location.api.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

/** Add or change a stock line. Species and location are given by name; a new location name creates the location. */
public record StockLineInput(@NotNull @Pattern(regexp = "LOG|WIP|SAWN") String itemType, @Size(max = 64) String code,
        @NotBlank @Size(max = 64) String species, @Size(max = 64) String grade, @Size(max = 64) String size,
        @Digits(integer = 3, fraction = 2) @PositiveOrZero BigDecimal lengthM, @NotBlank @Size(max = 64) String location,
        @NotNull @DecimalMin("0.001") @Digits(integer = 9, fraction = 3) BigDecimal quantityM3,
        @Digits(integer = 9, fraction = 3) @PositiveOrZero BigDecimal minThresholdM3) {
}
