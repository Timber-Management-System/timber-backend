package lk.timbertrack.sales.fr40_credit_control.api.dto;

import jakarta.validation.constraints.Size;

/** An optional note added to the payment reminder. */
public record ReminderInput(@Size(max = 1000) String note) {
}
