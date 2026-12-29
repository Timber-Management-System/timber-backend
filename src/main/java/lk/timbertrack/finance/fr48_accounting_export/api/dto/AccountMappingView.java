package lk.timbertrack.finance.fr48_accounting_export.api.dto;

import java.time.Instant;

/** Frontend-aligned account mapping view (AccountMapping). */
public record AccountMappingView(
    String id,
    String systemItem,
    String accountCode,
    String accountName,
    boolean active,
    Instant updatedAt,
    String adjustmentReason,
    Long version) {
}
