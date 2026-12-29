package lk.timbertrack.admin.fr57_master_data.api.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/** A standard size. speciesId empty = every species. Sawn products need all three dimensions. */
public record ProductSizeInput(
        @NotBlank @Pattern(regexp = "^[A-Za-z0-9_-]{2,20}$", message = "2 to 20 letters, digits, - or _") String code,
        @NotBlank @Size(max = 60) String product,
        @NotNull @Pattern(regexp = "SAWN|BY_PRODUCT") String category,
        Long speciesId,
        @Positive @Max(2000) Integer thicknessMm,
        @Positive @Max(3000) Integer widthMm,
        @Positive @Max(30000) Integer lengthMm,
        @NotBlank String unitCode,
        Boolean active,
        Long version) {
}
