package lk.timbertrack.sales.fr41_returns_complaints.api.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;

/**
 * A new return (S-23.3) or complaint (S-18.18). A return names the invoice and the lines that come back; it is always
 * inspected first. A complaint may name an invoice and items, and is inspected only when needsInspection is true.
 */
public record CaseInput(
        @NotNull @Pattern(regexp = "RETURN|COMPLAINT") String type,
        @NotBlank @Size(max = 40) String customerCode,
        @Size(max = 20) String invoiceId,
        @NotNull @Pattern(regexp = "QUALITY|WRONG_SIZE|SHORT_DELIVERY|DAMAGED|LATE_DELIVERY|BILLING|OTHER") String category,
        @NotNull @Pattern(regexp = "PHONE|EMAIL|PORTAL|VISIT") String channel,
        @NotNull @Size(max = 2000) String description,
        @Size(max = 50) List<@Valid CaseItemInput> items,
        Boolean needsInspection) {
}
