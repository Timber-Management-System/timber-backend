package lk.timbertrack.admin.fr57_master_data.api.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

/** A unit of measure. factor: of the base unit (m³ or m); left out for counted units. Code and type never change. */
public record UnitInput(
        @NotBlank @Pattern(regexp = "^[A-Za-z0-9]{1,8}$", message = "1 to 8 letters or digits") String code,
        @NotBlank @Size(max = 60) String name,
        @NotBlank @Size(max = 12) String symbol,
        @NotNull @Pattern(regexp = "VOLUME|LENGTH|COUNT") String unitType,
        @Positive @DecimalMax("1000000") BigDecimal factor,
        @Size(max = 120) String defaultFor,
        Boolean active,
        Long version) {
}
