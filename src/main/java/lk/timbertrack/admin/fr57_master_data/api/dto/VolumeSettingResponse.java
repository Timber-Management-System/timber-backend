package lk.timbertrack.admin.fr57_master_data.api.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

/** What the API returns for one admin.volume_settings row. Secret columns are never included. */
public record VolumeSettingResponse(
        Long id,
        String formula,
        BigDecimal barkAllowancePct,
        Short roundingScale,
        LocalDate effectiveFrom,
        String status,
        Long approvedBy,
        Long version,
        Instant createdAt,
        Long createdBy,
        Instant updatedAt,
        Long updatedBy) {
}
