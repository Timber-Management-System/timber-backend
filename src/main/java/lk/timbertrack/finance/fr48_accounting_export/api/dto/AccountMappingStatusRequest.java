package lk.timbertrack.finance.fr48_accounting_export.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Body for BR-09 deactivate/reactivate via POST /finance/accounting-export/mappings/{id}/status-adjustment. */
public record AccountMappingStatusRequest(
    @NotBlank @Size(max = 500) String reason,
    Long version) {
}
