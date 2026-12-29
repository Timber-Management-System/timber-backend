package lk.timbertrack.procurement.fr44_suppliers_purchase_orders.api.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import lk.timbertrack.core.web.OnCreate;
import lk.timbertrack.core.web.OnUpdate;

/**
 * Body for create (POST) and update (PUT) of procurement.suppliers.
 * PUT changes only the fields that are not null, and needs the current {@code version} (409 VERSION_CONFLICT if stale).
 * Server-filled fields (status, approvals, totals, audit columns) are not accepted here.
 */
public record SupplierRequest(
        @Size(max = 64) String supplierCode,
        @Size(max = 255) String name,
        @Pattern(regexp = "LOGS|CONSUMABLES|SPARES|SERVICES|TRANSPORT",
                message = "must be LOGS, CONSUMABLES, SPARES, SERVICES or TRANSPORT") String category,
        @Size(max = 255) String contactName,
        @Size(max = 32) String phone,
        @Email @Size(max = 254) String email,
        @Size(max = 4000) String address,
        @Size(max = 64) String taxNo,
        @PositiveOrZero Integer paymentTermsDays,
        @PositiveOrZero Short rating,
        @Size(max = 4000) String blockReason,
        @NotNull(groups = OnUpdate.class) Long version) {
}
