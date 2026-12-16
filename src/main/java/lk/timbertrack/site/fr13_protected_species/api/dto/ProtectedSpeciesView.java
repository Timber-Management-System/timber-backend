package lk.timbertrack.site.fr13_protected_species.api.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/**
 * One species on the list (S-03.5). {@code treesFlagged} = surveyed trees of this species (FR-11).
 * {@code history} = ADDED / UPDATED entries, oldest first; from / to are set when the status changed.
 */
public record ProtectedSpeciesView(
        long id,
        String code,
        String name,
        String scientificName,
        String status,
        String authority,
        String reference,
        int treesFlagged,
        LocalDate updatedAt,
        String updatedBy,
        List<Event> history,
        long version) {

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record Event(String action, String by, Instant at, String note, String from, String to) {
    }
}
