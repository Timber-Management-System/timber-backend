package lk.timbertrack.admin.fr57_master_data.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Add or edit a grade. The code cannot change; {@code active=false} deactivates (BR-09: no delete). */
public record GradeInput(
        @NotBlank @Size(max = 8) @Pattern(regexp = "[A-Za-z0-9-]+") String code,
        @NotBlank @Size(max = 60) String name,
        @NotBlank @Pattern(regexp = "SAWN_TIMBER|RAW_LOGS") String appliesTo,
        @Size(max = 200) String description,
        Boolean active,
        Long version) {
}
