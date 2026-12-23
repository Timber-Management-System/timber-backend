package lk.timbertrack.finance.fr48_accounting_export.api.dto;

import java.time.Instant;

/**
 * What the API returns for one finance.account_mappings row. Secret columns are never included.
 */
public record AccountMappingResponse(
    Long id,
    Long configId,
    String sourceType,
    String accountCode,
    String description,
    Boolean active,
    String adjustmentReason,
    Long version,
    Instant createdAt,
    Long createdBy,
    Instant updatedAt,
    Long updatedBy) {
}
