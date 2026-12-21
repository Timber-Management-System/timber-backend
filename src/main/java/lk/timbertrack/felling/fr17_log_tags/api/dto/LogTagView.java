package lk.timbertrack.felling.fr17_log_tags.api.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/**
 * One log as the FR-17 page shows it (frontend LogTag): its unique log ID (BR-03), the felled tree, permit and lot it
 * comes from, its size and volume (BR-13 Huber), how often its QR tag was printed and its history.
 * status is ACTIVE or VOIDED; stage is where the log is now (ACTIVE, IN_TRANSIT, RECEIVED, PROCESSED or VOIDED).
 * permitId is the permit number.
 */
public record LogTagView(
        String id,
        String logId,
        String felledRecordId,
        String felledRef,
        String treeId,
        String species,
        String permitId,
        String siteLot,
        Integer sequence,
        Integer ofLogs,
        BigDecimal length,
        BigDecimal diameter,
        BigDecimal volumeM3,
        String remarks,
        String status,
        String stage,
        int printCount,
        Instant lastPrintedAt,
        String createdBy,
        Instant createdAt,
        List<Event> history,
        long version) {

    /** TAGGED, PRINTED, CORRECTED or VOIDED. */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record Event(String action, String by, Instant at, String note, List<Change> changes) {
    }

    /** key = i18n key of the field (logTags.field.*). */
    public record Change(String key, String from, String to) {
    }
}
