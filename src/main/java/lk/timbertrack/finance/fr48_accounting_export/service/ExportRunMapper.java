package lk.timbertrack.finance.fr48_accounting_export.service;

import java.util.List;
import java.util.Map;
import lk.timbertrack.finance.fr48_accounting_export.api.dto.AccountMappingSnapshotItem;
import lk.timbertrack.finance.fr48_accounting_export.api.dto.ExportRunRequest;
import lk.timbertrack.finance.fr48_accounting_export.api.dto.ExportRunResponse;
import lk.timbertrack.finance.fr48_accounting_export.api.dto.ExportRunView;
import lk.timbertrack.finance.fr48_accounting_export.domain.ExportRun;

/** Plain Java mapping between ExportRun and its DTOs. */
public final class ExportRunMapper {

    public static final String SCHEDULED_TRIGGER = "Scheduled job";

    private ExportRunMapper() {
    }

    public static ExportRunResponse toResponse(ExportRun e) {
        List<String> scopes = AccountingExportJson.readStrings(e.getScopes());
        List<String> overlapRefs = AccountingExportJson.readStrings(e.getOverlapRefs());
        List<AccountMappingSnapshotItem> snapshot = AccountingExportJson.readSnapshot(e.getMappingSnapshot());
        return new ExportRunResponse(
            e.getId(),
            e.getConfigId(),
            e.getReference(),
            e.getAccountingSystem(),
            e.getExportMode(),
            scopes,
            e.getPeriodStart(),
            e.getPeriodEnd(),
            e.getFileId(),
            e.getRowCount(),
            e.getStatus(),
            e.getApprovalStatus(),
            e.getRerunOf(),
            e.getApprovedBy(),
            e.getReconciledBy(),
            e.getApprovedAt(),
            e.getApprovalNote(),
            Boolean.TRUE.equals(e.getOverlapFlag()),
            overlapRefs.isEmpty() ? null : overlapRefs,
            e.getOverlapReason(),
            e.getErrorMessage(),
            e.getFileName(),
            snapshot.isEmpty() ? null : snapshot,
            e.getVersion(),
            e.getCreatedAt(),
            e.getCreatedBy(),
            e.getUpdatedAt(),
            e.getUpdatedBy());
    }

    public static ExportRunView toView(ExportRun e, Map<Long, String> userNames) {
        List<String> scopes = AccountingExportJson.readStrings(e.getScopes());
        List<String> overlapRefs = AccountingExportJson.readStrings(e.getOverlapRefs());
        List<AccountMappingSnapshotItem> snapshot = AccountingExportJson.readSnapshot(e.getMappingSnapshot());
        boolean failed = "FAILED".equals(e.getStatus());
        String runStatus = failed ? "FAILED" : "SUCCESS";
        String approvalStatus = e.getApprovalStatus() != null
            ? e.getApprovalStatus()
            : ("APPROVED".equals(e.getStatus()) ? "APPROVED" : "PENDING");

        Long triggerUserId = e.getCreatedBy();
        String triggeredBy = triggerUserId == null
            ? SCHEDULED_TRIGGER
            : userNames.getOrDefault(triggerUserId, "User #" + triggerUserId);

        Long approverId = e.getApprovedBy() != null ? e.getApprovedBy() : e.getReconciledBy();
        String approvedBy = approverId == null
            ? null
            : userNames.getOrDefault(approverId, "User #" + approverId);

        String reference = e.getReference() != null ? e.getReference() : "ACC-" + e.getId();

        return new ExportRunView(
            String.valueOf(e.getId()),
            reference,
            e.getCreatedAt(),
            e.getAccountingSystem() == null ? "CSV_FILE" : e.getAccountingSystem(),
            e.getExportMode() == null ? "FILE_EXPORT" : e.getExportMode(),
            e.getPeriodStart(),
            e.getPeriodEnd(),
            scopes,
            failed ? null : e.getRowCount(),
            runStatus,
            e.getStatus(),
            approvalStatus,
            triggeredBy,
            triggerUserId == null ? null : String.valueOf(triggerUserId),
            e.getIdempotencyKey(),
            Boolean.TRUE.equals(e.getOverlapFlag()),
            overlapRefs.isEmpty() ? null : overlapRefs,
            e.getOverlapReason(),
            approvedBy,
            approverId == null ? null : String.valueOf(approverId),
            e.getApprovedAt(),
            e.getApprovalNote(),
            e.getErrorMessage(),
            e.getFileName(),
            snapshot.isEmpty() ? null : snapshot,
            e.getVersion());
    }

    /** Copies the non-null request fields onto the entity (create and partial update). */
    public static void apply(ExportRunRequest r, ExportRun e) {
        if (r.configId() != null) {
            e.setConfigId(r.configId());
        }
        if (r.periodStart() != null) {
            e.setPeriodStart(r.periodStart());
        }
        if (r.periodEnd() != null) {
            e.setPeriodEnd(r.periodEnd());
        }
        if (r.fileId() != null) {
            e.setFileId(r.fileId());
        }
        if (r.rowCount() != null) {
            e.setRowCount(r.rowCount());
        }
        if (r.rerunOf() != null) {
            e.setRerunOf(r.rerunOf());
        }
    }
}
