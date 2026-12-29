package lk.timbertrack.admin.fr57_master_data.api.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/** One species as screens S-22.1 / S-22.2 show it (frontend Species). id is for other modules' references. */
public record SpeciesView(
        Long id,
        String code,
        String scientificName,
        String nameEn,
        String nameSi,
        String nameTa,
        String tradeGroup,
        BigDecimal airDryDensity,
        BigDecimal yieldTargetPct,
        List<String> allowedGrades,
        boolean protectedSpecies,
        boolean specialPermit,
        String legalReference,
        boolean active,
        String deactivationReason,
        Instant updatedAt,
        long version,
        Usage usage) {

    /** Where the species is used (FR-57.2). */
    public record Usage(long fellingPermits, long surveyedTrees, long logsInYard, long stockItems, long priceListLines) {
    }
}
