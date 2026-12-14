package lk.timbertrack.sales.fr35_customers.api.dto;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import lk.timbertrack.core.web.OnCreate;
import lk.timbertrack.core.web.OnUpdate;

/**
 * Body for create (POST) and update (PUT) of sales.customers.
 * PUT changes only the fields that are not null, and needs the current {@code version} (409 VERSION_CONFLICT if stale).
 * Server-filled fields (status, approvals, totals, audit columns) are not accepted here.
 */
public record CustomerRequest(
        @NotBlank(groups = OnCreate.class) @Size(max = 64) String customerCode,
        @Size(max = 255) String name,
        @Size(max = 64) String type,
        @Digits(integer = 12, fraction = 2) @PositiveOrZero BigDecimal creditLimit,
        @PositiveOrZero Integer paymentTermsDays,
        Boolean onHold,
        @Size(max = 4000) String holdReason,
        @Size(max = 255) String contactName,
        @Email @Size(max = 254) String email,
        @Size(max = 32) String phone,
        @Size(max = 4000) String address,
        @Size(max = 255) String portalAccess,
        @NotNull(groups = OnUpdate.class) Long version) {
}
