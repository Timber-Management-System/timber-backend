package lk.timbertrack.site.fr14_replanting.api.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/** One planting job as S-03.6 shows it. {@code survivalPct} = surviving / planted, set after the first check. */
public record ReplantingView(
        String id,
        String recordId,
        LocalDate plantingDate,
        String siteLotId,
        String siteLot,
        String species,
        int treeCount,
        @JsonInclude(JsonInclude.Include.ALWAYS) Integer survivingCount,
        @JsonInclude(JsonInclude.Include.ALWAYS) LocalDate lastCheckDate,
        BigDecimal survivalPct,
        String teamId,
        String teamName,
        String supervisor,
        String notes,
        String status,
        String cancelReason,
        String createdBy,
        Instant createdAt,
        List<Event> history,
        long version) {

    /** action: CREATED, UPDATED or CANCELLED; note = the reason. */
    public record Event(String action, String by, Instant at, String note) {
    }
}
