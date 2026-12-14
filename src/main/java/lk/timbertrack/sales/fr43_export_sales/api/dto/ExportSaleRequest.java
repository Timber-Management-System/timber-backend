package lk.timbertrack.sales.fr43_export_sales.api.dto;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import lk.timbertrack.core.web.OnCreate;
import lk.timbertrack.core.web.OnUpdate;

/**
 * Body for create (POST) and update (PUT) of sales.export_sales.
 * PUT changes only the fields that are not null, and needs the current {@code version} (409 VERSION_CONFLICT if stale).
 * Server-filled fields (status, approvals, totals, reference, audit columns) are not accepted here.
 */
public record ExportSaleRequest(
        Long orderId,
        @NotNull(groups = OnCreate.class) Long customerId,
        @Size(max = 255) String destination,
        @Size(max = 64) String incoterm,
        @Size(min = 3, max = 3) String currency,
        @Digits(integer = 12, fraction = 2) @PositiveOrZero BigDecimal totalValue,
        @Size(max = 64) String containerNo,
        LocalDate etd,
        @Size(max = 255) String docStatus,
        @NotNull(groups = OnUpdate.class) Long version) {
}
