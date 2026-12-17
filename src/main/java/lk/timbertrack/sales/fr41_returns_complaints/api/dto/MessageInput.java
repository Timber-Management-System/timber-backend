package lk.timbertrack.sales.fr41_returns_complaints.api.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** S-23.7 A reply to the customer (external = true, shown in the portal) or an internal note. */
public record MessageInput(@NotNull @Size(max = 4000) String text, boolean external) {
}
