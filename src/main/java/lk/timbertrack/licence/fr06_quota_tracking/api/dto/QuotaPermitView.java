package lk.timbertrack.licence.fr06_quota_tracking.api.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * A permit's quota (frontend QuotaPermit). usedM3 is the total of APPROVED felling entries; blocked attempts never count.
 * version changes whenever the permit or its used quota changes; the form sends it back as expectedPermitVersion.
 */
public record QuotaPermitView(
        String id,
        String reference,
        String siteName,
        List<String> species,
        BigDecimal allocatedM3,
        BigDecimal usedM3,
        BigDecimal remainingM3,
        String status,
        LocalDate validFrom,
        LocalDate validUntil,
        long version,
        List<SpeciesQuota> speciesQuotas) {

    public record SpeciesQuota(String species, BigDecimal quotaM3, BigDecimal usedM3) {
    }
}
