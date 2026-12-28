package lk.timbertrack.admin.fr57_master_data.api.dto;

import java.time.LocalDate;
import java.util.List;

/**
 * A change waiting for a second person (S-22.8). kind: TAX_RATE or GRADE_RULES; id is used to approve or reject it.
 * effectiveFrom is empty when it applies as soon as it is approved. mine = the caller asked for it (BR-07).
 */
public record MasterDataChange(String kind, long id, String record, List<Difference> differences, LocalDate effectiveFrom,
        String requestedBy, boolean mine) {

    /** subject names the row the field belongs to (a grade code), or is empty. */
    public record Difference(String subject, String field, String from, String to) {
    }
}
