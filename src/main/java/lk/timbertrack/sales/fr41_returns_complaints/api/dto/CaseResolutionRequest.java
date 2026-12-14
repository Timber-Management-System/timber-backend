package lk.timbertrack.sales.fr41_returns_complaints.api.dto;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import lk.timbertrack.core.web.OnCreate;

/**
 * Body for adding one sales.case_resolutions row under its parent. The parent id comes from the URL.
 */
public record CaseResolutionRequest(
        @Size(max = 64) String type,
        @Digits(integer = 12, fraction = 2) @PositiveOrZero BigDecimal amount,
        @Size(max = 4000) String note) {
}
