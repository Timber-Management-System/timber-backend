package lk.timbertrack.transport.fr22_reconciliation.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Submit the reconciliation of an arrived trip. The counts and volumes come from the scanned logs; investigationCategory
 * explains a difference (MISSING_IN_TRANSIT, QR_DAMAGED, VOLUME_MISMATCH or OTHER).
 */
public record ReconcileRequest(
        @NotBlank @Size(max = 120) String submittedBy,
        @Pattern(regexp = "MISSING_IN_TRANSIT|QR_DAMAGED|VOLUME_MISMATCH|OTHER",
                message = "must be one of MISSING_IN_TRANSIT, QR_DAMAGED, VOLUME_MISMATCH, OTHER") String investigationCategory,
        @Size(max = 4000) String investigationNote) {
}
