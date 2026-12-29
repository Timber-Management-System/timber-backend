package lk.timbertrack.sales.fr41_returns_complaints.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

/**
 * One item of a case. For a return, description is the invoice line's description and the unit price is taken from that
 * line (the one sent is ignored).
 */
public record CaseItemInput(@NotBlank @Size(max = 300) String description, @NotNull BigDecimal quantityM3, BigDecimal unitPrice) {
}
