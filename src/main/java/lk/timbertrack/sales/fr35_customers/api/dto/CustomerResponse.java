package lk.timbertrack.sales.fr35_customers.api.dto;

import java.math.BigDecimal;
import java.time.Instant;

/** What the API returns for one sales.customers row. Secret columns are never included. */
public record CustomerResponse(
        Long id,
        String customerCode,
        String name,
        String type,
        BigDecimal creditLimit,
        Integer paymentTermsDays,
        Boolean onHold,
        String holdReason,
        String contactName,
        String email,
        String phone,
        String address,
        String portalAccess,
        Long version,
        Instant createdAt,
        Long createdBy,
        Instant updatedAt,
        Long updatedBy) {
}
