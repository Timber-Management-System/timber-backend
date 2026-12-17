package lk.timbertrack.sales.fr39_invoicing_payments.api.dto;

import jakarta.validation.constraints.Size;

/** A reason for voiding (BR-09: at least 10 characters, checked by the service so the error names the rule). */
public record ReasonRequest(@Size(max = 500) String reason) {
}
