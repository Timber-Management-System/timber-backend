package lk.timbertrack.felling.fr19_offline_capture.api.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/**
 * GET /field-capture/reference: everything the phone stores before it goes offline.
 * Only permits that are ACTIVE and in date today, their OPEN lots, and the APPROVED trees on those lots are included.
 */
public record OfflineReferenceResponse(
        Instant serverTime,
        LocalDate today,
        /** BR-10: field data must reach the server within this many days. */
        int entryDeadlineDays,
        List<Permit> permits,
        List<Lot> lots,
        List<Tree> trees,
        List<Species> species,
        /** The APPROVED volume settings in force today (BR-13 / BR-15), or null when none is approved. */
        VolumeSettings volumeSettings) {

    /** quotaLeftM3 = totalQuotaM3 minus the approved felling entries (FR-06); the server checks it again on sync (BR-01). */
    public record Permit(Long id, String permitNo, Long siteId, LocalDate validFrom, LocalDate expiresOn, String quotaType,
            Integer quotaTrees, BigDecimal totalQuotaM3, List<Long> lotIds, BigDecimal quotaLeftM3) {
    }

    public record Lot(Long id, String lotNo, Long siteId, String siteCode, String siteName, BigDecimal latitude, BigDecimal longitude) {
    }

    public record Tree(Long id, String tagNo, Long lotId, Long speciesId, BigDecimal estVolumeM3, BigDecimal latitude,
            BigDecimal longitude, boolean isProtected) {
    }

    /** nameSi and nameTa are the Sinhala and Tamil names (FR-57), null when not entered. */
    public record Species(Long id, String code, String commonName, boolean isProtected, List<String> allowedGrades, String nameSi,
            String nameTa) {
    }

    public record VolumeSettings(String formula, BigDecimal barkAllowancePct, Integer roundingScale, String barkBasis,
            String volumeUnit, String diameterUnit, LocalDate effectiveFrom) {
    }
}
