package lk.timbertrack.finance.fr48_accounting_export.service;

import lk.timbertrack.finance.fr48_accounting_export.api.dto.ExportRunRequest;
import lk.timbertrack.finance.fr48_accounting_export.api.dto.ExportRunResponse;
import lk.timbertrack.finance.fr48_accounting_export.domain.ExportRun;

/** Plain Java mapping between ExportRun and its DTOs. Add a field here when you add a column. */
public final class ExportRunMapper {

    private ExportRunMapper() {
    }

    public static ExportRunResponse toResponse(ExportRun e) {
        return new ExportRunResponse(
                e.getId(),
                e.getConfigId(),
                e.getPeriodStart(),
                e.getPeriodEnd(),
                e.getFileId(),
                e.getRowCount(),
                e.getStatus(),
                e.getRerunOf(),
                e.getApprovedBy(),
                e.getVersion(),
                e.getCreatedAt(),
                e.getCreatedBy(),
                e.getUpdatedAt(),
                e.getUpdatedBy());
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
