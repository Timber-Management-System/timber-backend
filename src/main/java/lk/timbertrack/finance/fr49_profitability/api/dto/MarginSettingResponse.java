package lk.timbertrack.finance.fr49_profitability.api.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

/** What the API returns for one finance.margin_settings row. Secret columns are never included. */
public record MarginSettingResponse(
        Long id,
        BigDecimal targetMarginPct,
        BigDecimal warningMarginPct,
        LocalDate effectiveFrom,
        Long version,
        Instant createdAt,
        Long createdBy,
        Instant updatedAt,
        Long updatedBy) {
}
