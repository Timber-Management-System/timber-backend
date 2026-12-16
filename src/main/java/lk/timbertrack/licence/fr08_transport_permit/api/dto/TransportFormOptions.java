package lk.timbertrack.licence.fr08_transport_permit.api.dto;

import java.math.BigDecimal;
import java.util.List;

/**
 * Choices for the record dialog: ACTIVE felling permits (FR-05) with their quota left (FR-06), and the QR-tagged logs
 * (FR-17) of those permits that are not already on an open transport permit (BR-03).
 */
public record TransportFormOptions(List<ParentPermit> parentPermits, List<Log> logs) {

    public record ParentPermit(String value, String label, String siteName, String species, BigDecimal totalQuotaM3,
            BigDecimal remainingQuotaM3) {
    }

    public record Log(String logId, String parentPermitId, String species, BigDecimal lengthM, BigDecimal diameterCm, BigDecimal volumeM3) {
    }
}
