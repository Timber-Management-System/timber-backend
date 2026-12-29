package lk.timbertrack.licence.fr05_felling_permit.api.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/**
 * A felling permit as the screens show it (frontend FellingPermit). Names, not ids: the licence number, site name,
 * lot numbers and species names. usedM3 is the approved felling recorded against the permit (FR-06).
 */
public record PermitView(
        String id,
        String permitNo,
        String licenceNo,
        String issuedBy,
        LocalDate validFrom,
        LocalDate validUntil,
        String site,
        List<String> lots,
        List<String> species,
        String quotaType,
        BigDecimal quotaM3,
        Integer quotaTrees,
        List<SpeciesQuota> speciesQuotas,
        BigDecimal usedM3,
        String volumeMethod,
        String status,
        String notes,
        String decisionReason,
        List<Amendment> amendments,
        String createdBy,
        Long createdById,
        Long approvedBy,
        Instant updatedAt,
        long version) {

    public record SpeciesQuota(String species, BigDecimal quotaM3, BigDecimal usedM3) {
    }

    public record Amendment(String id, BigDecimal fromM3, BigDecimal toM3, LocalDate effectiveFrom, String authorityRef, String reason,
            String documentName, String by, Instant at) {
    }
}
