package lk.timbertrack.admin.fr57_master_data.api.dto;

import java.time.Instant;
import java.time.LocalDate;

/**
 * The volume settings every module uses (frontend VolumeSettings). lockedSince is the day the first log was
 * recorded: from then on method, barkBasis and diameterUnit cannot change (BR-13). Names, not ids, for the screen.
 */
public record VolumeSettingsView(
        String method,
        String barkBasis,
        String volumeUnit,
        String diameterUnit,
        String byProductsCountAs,
        int roundingScale,
        LocalDate lockedSince,
        String approvedBy,
        Instant updatedAt,
        String updatedBy) {
}
