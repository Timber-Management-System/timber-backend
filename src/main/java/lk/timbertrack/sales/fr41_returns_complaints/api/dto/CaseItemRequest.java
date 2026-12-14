package lk.timbertrack.sales.fr41_returns_complaints.api.dto;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import lk.timbertrack.core.web.OnCreate;

/**
 * Body for adding one sales.case_items row under its parent. The parent id comes from the URL.
 */
public record CaseItemRequest(
        Long invoiceLineId,
        Long stockItemId,
        @Digits(integer = 9, fraction = 3) @PositiveOrZero BigDecimal quantityM3,
        @Size(max = 4000) String reason) {
}
