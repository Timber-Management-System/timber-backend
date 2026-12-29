package lk.timbertrack.inventory.fr32_stock_take_alerts.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Approve one counted line: book its variance as a stock adjustment of this type, with an audit note. */
public record ReconcileLineRequest(
        @NotBlank @Pattern(regexp = "WRITE_OFF_SHRINKAGE|COUNT_CORRECTION|DAMAGE_SCRAP") String adjustmentType,
        @Size(max = 64) String reasonCode,
        @NotBlank @Size(max = 1000) String auditNote) {
}
