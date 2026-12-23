package lk.timbertrack.finance.fr48_accounting_export.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lk.timbertrack.core.security.Action;
import lk.timbertrack.core.security.Area;
import lk.timbertrack.core.security.RequirePermission;
import lk.timbertrack.core.web.ApiPaths;
import lk.timbertrack.finance.fr48_accounting_export.api.dto.AccountMappingInputRequest;
import lk.timbertrack.finance.fr48_accounting_export.api.dto.AccountMappingStatusRequest;
import lk.timbertrack.finance.fr48_accounting_export.api.dto.AccountMappingView;
import lk.timbertrack.finance.fr48_accounting_export.api.dto.AccountingConnectionRequest;
import lk.timbertrack.finance.fr48_accounting_export.api.dto.AccountingConnectionResponse;
import lk.timbertrack.finance.fr48_accounting_export.api.dto.AccountingExportWorkspaceResponse;
import lk.timbertrack.finance.fr48_accounting_export.api.dto.ConnectionTestResponse;
import lk.timbertrack.finance.fr48_accounting_export.api.dto.ExportRunResponse;
import lk.timbertrack.finance.fr48_accounting_export.api.dto.RunAccountingExportRequest;
import lk.timbertrack.finance.fr48_accounting_export.service.AccountingConfigService;
import lk.timbertrack.finance.fr48_accounting_export.service.AccountingExportExtrasService;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * FR-48 Accounting export: workspace, connection settings, account mapping lifecycle (BR-09), and export execution.
 * Controllers only translate HTTP to service calls. No business logic and no repositories here.
 */
@RestController
@RequestMapping(ApiPaths.V1 + "/finance/accounting-export")
@Tag(name = "FR-48 Accounting export")
public class AccountingExportExtrasController {

    private final AccountingExportExtrasService extrasService;
    private final AccountingConfigService configService;

    public AccountingExportExtrasController(
        AccountingExportExtrasService extrasService,
        AccountingConfigService configService) {
        this.extrasService = extrasService;
        this.configService = configService;
    }

    @GetMapping
    @RequirePermission(area = Area.INVOICES_PAYMENTS, action = Action.READ)
    @Operation(summary = "Get accounting export workspace (connection config, mappings, and runs)")
    public AccountingExportWorkspaceResponse workspace() {
        return extrasService.getWorkspace();
    }

    @PutMapping("/connection")
    @RequirePermission(area = Area.INVOICES_PAYMENTS, action = Action.UPDATE)
    @Operation(summary = "Save accounting connection and schedule settings")
    public AccountingConnectionResponse saveConnection(@Validated @RequestBody AccountingConnectionRequest request) {
        return configService.saveConnection(request);
    }

    @PostMapping("/connection/test")
    @RequirePermission(area = Area.INVOICES_PAYMENTS, action = Action.UPDATE)
    @Operation(summary = "Validate and test the accounting connection configuration")
    public ConnectionTestResponse testConnection(@Validated @RequestBody AccountingConnectionRequest request) {
        return configService.testConnection(request);
    }

    @PostMapping("/mappings")
    @ResponseStatus(HttpStatus.CREATED)
    @RequirePermission(area = Area.INVOICES_PAYMENTS, action = Action.UPDATE)
    @Operation(summary = "Create an account mapping under the active accounting config")
    public AccountMappingView createMapping(@Validated @RequestBody AccountMappingInputRequest request) {
        return configService.createMapping(request);
    }

    @PutMapping("/mappings/{id}")
    @RequirePermission(area = Area.INVOICES_PAYMENTS, action = Action.UPDATE)
    @Operation(summary = "Update an active account mapping (inactive mappings are locked under BR-09)")
    public AccountMappingView updateMapping(
        @PathVariable Long id,
        @Validated @RequestBody AccountMappingInputRequest request) {
        return configService.updateMapping(id, request);
    }

    @PostMapping("/mappings/{id}/status-adjustment")
    @RequirePermission(area = Area.INVOICES_PAYMENTS, action = Action.UPDATE)
    @Operation(summary = "Deactivate or reactivate an account mapping with a mandatory reason (BR-09)")
    public AccountMappingView toggleMappingStatus(
        @PathVariable Long id,
        @Validated @RequestBody AccountMappingStatusRequest request) {
        return configService.toggleMappingStatus(id, request);
    }

    @PostMapping("/run")
    @ResponseStatus(HttpStatus.CREATED)
    @RequirePermission(area = Area.INVOICES_PAYMENTS, action = Action.CREATE)
    @Operation(
        summary = "Build the accounting export file for a period using active account mappings and record an export run",
        description = "Reads posted/cleared financial data only, freezes an immutable mapping snapshot, and detects overlapping runs.")
    public ExportRunResponse run(@Validated @RequestBody RunAccountingExportRequest request) {
        return extrasService.run(request);
    }
}
