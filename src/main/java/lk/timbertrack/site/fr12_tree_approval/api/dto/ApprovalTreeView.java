package lk.timbertrack.site.fr12_tree_approval.api.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/**
 * One row of the S-03.4 approval queue: the FR-11 tree, its FR-10 lot, the lot's permit (FR-05 / FR-06 figures) and
 * the FR-13 flags. status: PENDING (FR-11 PENDING_APPROVAL), APPROVED, REJECTED, PROTECTED, FELLED.
 * {@code committedM3} = approved, not yet felled trees on the same permit (this tree left out);
 * {@code quotaLeftM3} = allocated - used - committed, never below 0.
 */
public record ApprovalTreeView(
        String id,
        String treeCode,
        String species,
        String siteLotId,
        String lot,
        BigDecimal latitude,
        BigDecimal longitude,
        BigDecimal girthCm,
        BigDecimal heightM,
        BigDecimal volumeM3,
        String photo,
        String notes,
        String surveyedBy,
        Instant surveyedAt,
        String status,
        String permitId,
        @JsonInclude(JsonInclude.Include.ALWAYS) PermitSnapshot permit,
        BigDecimal committedM3,
        BigDecimal quotaLeftM3,
        @JsonProperty("isProtected") boolean isProtected,
        @JsonProperty("isRestricted") boolean isRestricted,
        List<Event> history,
        long version) {

    public record PermitSnapshot(String reference, String status, LocalDate validUntil, List<String> species, BigDecimal allocatedM3,
            BigDecimal usedM3) {
    }

    /** action: APPROVED, REJECTED or REOPENED; note = the approver's note or the reason. */
    public record Event(String action, String by, Instant at, String note) {
    }
}
