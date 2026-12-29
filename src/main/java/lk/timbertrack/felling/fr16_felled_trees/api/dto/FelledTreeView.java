package lk.timbertrack.felling.fr16_felled_trees.api.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * One felled tree as the FR-16 page shows it (frontend FelledTree): the tree, its lot, permit, work order, team and
 * coordinator by name, the measurements, the FR-06 quota entries that took its volume and its history.
 * permitId is the permit number. status: PENDING_LOGS, LOGGED (FR-17 tagged its logs) or VOIDED.
 */
public record FelledTreeView(
        String id,
        String recordId,
        LocalDate fellingDate,
        String workOrderId,
        String workOrderRef,
        String siteLotId,
        String siteLot,
        String permitId,
        String treeRecordId,
        String treeId,
        String species,
        String teamId,
        String fellingTeam,
        String coordinator,
        BigDecimal actualLength,
        BigDecimal actualDiameter,
        BigDecimal volumeM3,
        Integer logCount,
        String remarks,
        String status,
        List<String> quotaEntryRefs,
        String recordedBy,
        Instant recordedAt,
        List<Event> history,
        long version) {

    /** RECORDED, CORRECTED, VOIDED or LOGGED. note = the reason; changes = what a correction changed. */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record Event(String action, String by, Instant at, String note, List<Change> changes, Quota quota) {
    }

    /** key = i18n key of the field (felledTrees.field.*). */
    public record Change(String key, String from, String to) {
    }

    /** What happened to the permit quota, as an i18n key (felledTrees.quota.*) and its values. */
    public record Quota(String key, Map<String, Object> values) {
    }
}
