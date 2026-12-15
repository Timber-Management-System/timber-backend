package lk.timbertrack.felling.fr15_work_orders.api.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Add or change a felling team. {@code code} e.g. TEAM-A (capitals, digits, dashes); {@code leader} the name or user id
 * of someone who may coordinate felling; {@code active} false takes the team off the drop-downs.
 */
public record TeamInput(
        @NotBlank @Pattern(regexp = "[A-Z0-9][A-Z0-9-]{1,19}") String code,
        @NotBlank @Size(max = 80) String name,
        @NotBlank @Size(max = 200) String leader,
        @NotNull @Min(1) @Max(50) Integer members,
        Boolean active,
        Long version) {
}
