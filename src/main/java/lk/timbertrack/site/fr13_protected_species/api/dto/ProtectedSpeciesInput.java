package lk.timbertrack.site.fr13_protected_species.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Add / edit one entry of the list. {@code name} must be a species in master data (FR-57), by code or any of its names.
 * {@code reason} (10+ characters) is required when editing; {@code version} is the version the user saw.
 */
public record ProtectedSpeciesInput(
        @NotBlank @Size(max = 120) String name,
        @Size(max = 200) String scientificName,
        @NotBlank @Pattern(regexp = "PROTECTED|RESTRICTED|DELISTED") String status,
        @NotBlank @Pattern(regexp = "FOREST|WILDLIFE|OTHER") String authority,
        @NotBlank @Size(max = 200) String reference,
        @Size(max = 1000) String reason,
        Long version) {
}
