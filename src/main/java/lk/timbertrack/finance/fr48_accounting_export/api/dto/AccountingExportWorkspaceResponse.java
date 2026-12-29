package lk.timbertrack.finance.fr48_accounting_export.api.dto;

import java.util.List;

/** Workspace payload for GET /api/v1/finance/accounting-export (AccountingExportWorkspace). */
public record AccountingExportWorkspaceResponse(
    AccountingConnectionResponse config,
    List<AccountMappingView> mappings,
    List<ExportRunView> runs) {
}
