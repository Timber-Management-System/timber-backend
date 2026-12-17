package lk.timbertrack.sales.fr42_customer_portal.api.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** The customer's reply on one of their cases. */
public record PortalMessageInput(@NotNull @Size(max = 4000) String text) {
}
