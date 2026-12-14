package lk.timbertrack.finance.fr48_accounting_export.api;

import com.fasterxml.jackson.databind.JsonNode;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lk.timbertrack.core.security.Action;
import lk.timbertrack.core.security.Area;
import lk.timbertrack.core.security.RequirePermission;
import lk.timbertrack.core.web.ApiPaths;
import lk.timbertrack.finance.fr48_accounting_export.service.AccountingExportExtrasService;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** FR-48 Accounting export: report, search, print and workflow endpoints (see AccountingExportExtrasService). */
@RestController
@RequestMapping(ApiPaths.V1)
@Tag(name = "FR-48 Accounting export")
public class AccountingExportExtrasController {

    private final AccountingExportExtrasService service;

    public AccountingExportExtrasController(AccountingExportExtrasService service) {
        this.service = service;
    }

    @PostMapping("/finance/accounting-export/run")
    @RequirePermission(area = Area.INVOICES_PAYMENTS, action = Action.CREATE)
    @Operation(summary = "Build the export file for a period (period_start, period_end) using account_mappings; store it with FileStorage; insert an export_runs row", description = "Not built yet: returns 501 NOT_IMPLEMENTED until FR-48 is done.")
    public JsonNode run(@RequestBody(required = false) JsonNode body) {
        return service.run(body);
    }
}
