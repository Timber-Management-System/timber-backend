package lk.timbertrack.finance.fr49_profitability.api.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * S-28.7 margin targets. minimumPct: below this a line is red. warnWithinPts: a line is amber only when it is more than
 * this many points under its target; closer than that counts as nearly there. effectiveFrom is sent back on read and ignored on save (a save applies from today).
 */
public record MarginTargets(
        @NotNull @DecimalMin("0") @DecimalMax("100") BigDecimal targetPct,
        @NotNull @DecimalMin("0") @DecimalMax("100") BigDecimal minimumPct,
        @DecimalMin("0") @DecimalMax("50") BigDecimal warnWithinPts,
        @NotNull @Size(max = 200) List<@Valid SpeciesTarget> speciesTargets,
        LocalDate effectiveFrom) {

    /** targetPct empty = the species uses the company target. species is the name, filled on read. */
    public record SpeciesTarget(@NotNull Long speciesId, String species,
            @DecimalMin("0") @DecimalMax("100") BigDecimal targetPct) {
    }
}
