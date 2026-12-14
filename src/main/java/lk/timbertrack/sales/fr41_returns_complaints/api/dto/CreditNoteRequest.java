package lk.timbertrack.sales.fr41_returns_complaints.api.dto;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import lk.timbertrack.core.web.OnCreate;
import lk.timbertrack.core.web.OnUpdate;

/**
 * Body for create (POST) and update (PUT) of sales.credit_notes.
 * PUT changes only the fields that are not null, and needs the current {@code version} (409 VERSION_CONFLICT if stale).
 * Server-filled fields (status, approvals, totals, credit_note_no, audit columns) are not accepted here.
 */
public record CreditNoteRequest(
        Long invoiceId,
        Long caseId,
        @Digits(integer = 12, fraction = 2) @PositiveOrZero BigDecimal amount,
        @Size(max = 4000) String reason,
        @NotNull(groups = OnUpdate.class) Long version) {
}
