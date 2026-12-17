package lk.timbertrack.sales.fr39_invoicing_payments.api.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.util.List;

/**
 * A new invoice (the frontend's NewInvoiceInput plus {@code issue}). orderRef is optional: an invoice is normally made
 * from an order that is ready, dispatched or delivered. {@code issue: false} keeps it as a draft for checking first.
 */
public record InvoiceInput(@NotBlank @Size(max = 40) String customerCode, @Size(max = 40) String orderRef, @NotNull LocalDate issueDate,
        @NotNull @Size(min = 1, max = 50) List<@Valid @NotNull InvoiceLineInput> lines, boolean issue) {
}
