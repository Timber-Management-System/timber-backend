package lk.timbertrack.inventory.fr32_stock_take_alerts.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Send one counted line back for a recount, saying why (BR-09: kept, never deleted). */
public record RejectLineRequest(@NotBlank @Size(max = 1000) String reason) {
}
