package lk.timbertrack.admin.fr57_master_data.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

/** Volume and calculation settings (frontend VolumeSettingsInput, screen S-12.4). */
public record VolumeSettingsInput(
        @NotBlank @Pattern(regexp = "SMALIAN|HUBER|NEWTON") String method,
        @NotBlank @Pattern(regexp = "UNDER_BARK|OVER_BARK") String barkBasis,
        @NotBlank @Pattern(regexp = "M3|M3_CFT") String volumeUnit,
        @NotBlank @Pattern(regexp = "CM|M|IN") String diameterUnit,
        @NotBlank @Pattern(regexp = "BY_PRODUCT|WASTAGE") String byProductsCountAs) {
}
