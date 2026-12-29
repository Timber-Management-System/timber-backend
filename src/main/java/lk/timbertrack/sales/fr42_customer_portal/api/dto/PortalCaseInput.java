package lk.timbertrack.sales.fr42_customer_portal.api.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** S-24.7 A complaint or return raised by the customer. A return names one of their issued invoices. */
public record PortalCaseInput(
        @NotNull @Pattern(regexp = "RETURN|COMPLAINT") String type,
        @Size(max = 20) String invoiceId,
        @NotNull @Pattern(regexp = "QUALITY|WRONG_SIZE|SHORT_DELIVERY|DAMAGED|LATE_DELIVERY|BILLING|OTHER") String category,
        @NotNull @Size(max = 2000) String description) {
}
