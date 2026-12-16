package lk.timbertrack.licence.fr06_quota_tracking.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Record felling against a permit (frontend FellingEntryInput). The officer comes from the session.
 * The rest of the checks answer with the quota codes (INVALID_INPUT, QUOTA_EXCEEDED ...) so the screen can explain them.
 */
public record FellingEntryInput(
        @NotBlank String permitId,
        @NotNull LocalDate fellingDate,
        @NotBlank String species,
        @NotNull Integer logCount,
        @NotNull BigDecimal volumeM3,
        Long expectedPermitVersion) {
}
