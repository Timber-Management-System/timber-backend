package lk.timbertrack.finance.fr48_accounting_export.api.dto;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/**
 * What the API returns for one finance.export_runs row. Secret columns are never included.
 */
public record ExportRunResponse(
    Long id,
    Long configId,
    String reference,
    String accountingSystem,
    String exportMode,
    List<String> scopes,
    LocalDate periodStart,
    LocalDate periodEnd,
    Long fileId,
    Integer rowCount,
    String status,
    String approvalStatus,
    Long rerunOf,
    Long approvedBy,
    Long reconciledBy,
    Instant approvedAt,
    String approvalNote,
    Boolean overlapFlag,
    List<String> overlapRefs,
    String overlapReason,
    String errorMessage,
    String fileName,
    List<AccountMappingSnapshotItem> mappingSnapshot,
    Long version,
    Instant createdAt,
    Long createdBy,
    Instant updatedAt,
    Long updatedBy) {
}
