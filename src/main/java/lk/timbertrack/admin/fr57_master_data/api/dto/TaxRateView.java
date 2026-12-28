package lk.timbertrack.admin.fr57_master_data.api.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

/**
 * One tax rate. status is PENDING, REJECTED, or for an approved rate SCHEDULED, ACTIVE or EXPIRED by today's date.
 * mine is true when the signed-in user created it, so cannot approve it (BR-07).
 */
public record TaxRateView(Long id, String code, String name, String taxType, BigDecimal ratePct, String appliesTo,
        LocalDate effectiveFrom, LocalDate effectiveTo, String status, boolean mine, String createdBy, String decidedBy,
        Instant decidedAt, String decisionNote) {
}
