package lk.timbertrack.reporting.fr51_felling_production.api.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * FR-51 felling, production and yield (the frontend's FellingProductionData). Volumes are m³ in the volume method and
 * bark basis in force (FR-57, BR-13, BR-15), so felling and sawmill figures can be compared.
 */
public record FellingProductionReport(LocalDate from, LocalDate to, List<Felling> felling, List<Run> runs, Settings settings) {

    /** Felled trees (FR-16, not voided) grouped by day, site, permit and species. */
    public record Felling(LocalDate date, String site, String permitRef, String species, int trees, int logs, BigDecimal volumeM3,
            String basis, String method) {
    }

    /**
     * One processing order with saved or posted output (FR-25, FR-26). inputM3: the logs issued to it; outputM3: the
     * sawn output; wastage: by SAWDUST, SLABS, TRIMMINGS and DEFECTS; byProductM3: wastage sold or reused.
     */
    public record Run(String orderId, LocalDate date, String machine, String species, int logs, BigDecimal inputM3, String inputBasis,
            BigDecimal outputM3, String outputBasis, String method, Map<String, BigDecimal> wastage, BigDecimal byProductM3) {
    }

    /** method and basis in force (FR-57); yieldTargetPct and yieldLowPct from the production settings (default 50 and 42). */
    public record Settings(String method, String barkBasis, BigDecimal yieldTargetPct, BigDecimal yieldLowPct) {
    }
}
