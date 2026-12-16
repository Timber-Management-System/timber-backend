package lk.timbertrack.site.fr14_replanting.api.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

/**
 * Record or edit a planting job (S-03.6). {@code teamId} is the team code or id (FR-15 teams), {@code species} a master
 * data species. {@code survivingCount} / {@code lastCheckDate} only once COMPLETED. Editing needs {@code reason} (10+).
 */
public record ReplantingInput(
        @NotNull @JsonFormat(pattern = "yyyy-MM-dd") LocalDate plantingDate,
        @NotNull Long siteLotId,
        @NotBlank @Size(max = 120) String species,
        @NotNull @Min(1) @Max(10000) Integer treeCount,
        @Min(0) Integer survivingCount,
        @JsonFormat(pattern = "yyyy-MM-dd") LocalDate lastCheckDate,
        @NotBlank @Size(max = 60) String teamId,
        @NotBlank @Size(max = 200) String supervisor,
        @Size(max = 1000) String notes,
        @NotBlank @Pattern(regexp = "PLANNED|IN_PROGRESS|COMPLETED") String status,
        @Size(max = 1000) String reason,
        Long version) {
}
