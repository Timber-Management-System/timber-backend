package lk.timbertrack.admin.fr57_master_data.api.dto;

import java.time.LocalDate;

/**
 * One line of the protected species register (S-22.3). {@code entryId} is the FR-13 list entry; it is null for a species
 * flagged as protected in master data that has no legal entry yet. {@code since} and {@code approvedBy} are when and by
 * whom the current status was set.
 */
public record ProtectedRegisterRow(Long entryId, String code, String name, String scientificName, String localName,
        String authority, String legalReference, String status, LocalDate since, String approvedBy, long blockedAttempts) {
}
