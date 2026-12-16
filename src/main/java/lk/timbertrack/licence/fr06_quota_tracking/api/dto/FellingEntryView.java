package lk.timbertrack.licence.fr06_quota_tracking.api.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

/** One felling entry (frontend FellingEntry). BLOCKED entries carry the reason and code and never count as used. */
public record FellingEntryView(
        String id,
        String reference,
        String permitId,
        String permitReference,
        LocalDate fellingDate,
        String siteName,
        String species,
        Integer logCount,
        BigDecimal volumeM3,
        BigDecimal remainingAfterM3,
        String status,
        String blockedReason,
        String blockedCode,
        String recordedBy,
        Instant recordedAt) {
}
