package lk.timbertrack.finance.fr48_accounting_export.api.dto;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/** Frontend-aligned export run view (ExportRun) plus workflowStatus and version for optimistic locking. */
public record ExportRunView(
    String id,
    String reference,
    Instant ranAt,
    String system,
    String mode,
    LocalDate periodStart,
    LocalDate periodEnd,
    List<String> scopes,
    Integer recordCount,
    String status,
    String workflowStatus,
    String approvalStatus,
    String triggeredBy,
    String triggeredById,
    String idempotencyKey,
    Boolean overlapFlag,
    List<String> overlapRefs,
    String overlapReason,
    String approvedBy,
    String approvedById,
    Instant approvedAt,
    String approvalNote,
    String errorMessage,
    String fileName,
    List<AccountMappingSnapshotItem> mappingSnapshot,
    Long version) {
}
