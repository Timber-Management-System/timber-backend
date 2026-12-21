package lk.timbertrack.finance.fr48_accounting_export.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import lk.timbertrack.core.security.Action;
import lk.timbertrack.core.security.Area;
import lk.timbertrack.core.security.RequirePermission;
import lk.timbertrack.core.web.ApiPaths;
import lk.timbertrack.core.web.PageQuery;
import lk.timbertrack.core.web.PageResponse;
import lk.timbertrack.finance.fr48_accounting_export.api.dto.ApproveExportRunRequest;
import lk.timbertrack.finance.fr48_accounting_export.api.dto.ExportRunResponse;
import lk.timbertrack.finance.fr48_accounting_export.api.dto.ExportRunView;
import lk.timbertrack.finance.fr48_accounting_export.api.dto.RetryExportRunRequest;
import lk.timbertrack.finance.fr48_accounting_export.api.dto.RunAccountingExportRequest;
import lk.timbertrack.finance.fr48_accounting_export.service.AccountingExportExtrasService;
import lk.timbertrack.finance.fr48_accounting_export.service.AccountingExportFileBuilder;
import lk.timbertrack.finance.fr48_accounting_export.service.ExportRunService;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * FR-48 Accounting export: REST endpoints for finance.export_runs.
 * Controllers only translate HTTP to service calls. No business logic and no repositories here.
 * There is no DELETE endpoint on purpose (BR-09): records are never deleted.
 */
@RestController
@RequestMapping(ApiPaths.V1 + "/finance/accounting-export/runs")
@Tag(name = "FR-48 Accounting export")
public class ExportRunController {

    private final ExportRunService service;
    private final AccountingExportExtrasService extrasService;

    public ExportRunController(ExportRunService service, AccountingExportExtrasService extrasService) {
        this.service = service;
        this.extrasService = extrasService;
    }

    @GetMapping
    @RequirePermission(area = Area.INVOICES_PAYMENTS, action = Action.READ)
    @Operation(summary = "List export runs", description = "1-based paging: page, pageSize (max 100), sort=field,asc|desc, q=search text, and any filter field as a query parameter.")
    public PageResponse<ExportRunResponse> list(@ParameterObject PageQuery page, @RequestParam Map<String, String> params) {
        return service.list(page, params);
    }

    @GetMapping("/{id}")
    @RequirePermission(area = Area.INVOICES_PAYMENTS, action = Action.READ)
    @Operation(summary = "Get one export run")
    public ExportRunResponse get(@PathVariable Long id) {
        return service.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @RequirePermission(area = Area.INVOICES_PAYMENTS, action = Action.CREATE)
    @Operation(summary = "Execute a new accounting export batch", description = "Supports Idempotency-Key header and body idempotencyKey deduplication.")
    public ExportRunView createRun(@Validated @RequestBody RunAccountingExportRequest request) {
        return extrasService.runForWorkspace(request);
    }

    @PostMapping("/{id}/retry")
    @ResponseStatus(HttpStatus.CREATED)
    @RequirePermission(area = Area.INVOICES_PAYMENTS, action = Action.CREATE)
    @Operation(summary = "Retry a FAILED export run with current active mappings")
    public ExportRunView retry(
        @PathVariable Long id,
        @Validated @RequestBody(required = false) RetryExportRunRequest body) {
        return extrasService.retry(id, body);
    }

    @PostMapping("/{id}/approve")
    @RequirePermission(area = Area.INVOICES_PAYMENTS, action = Action.APPROVE)
    @Operation(
        summary = "Approve or reconcile an export run",
        description = "Overlapping and PENDING_APPROVAL runs enforce BR-07 maker-checker; routine non-overlapping runs allow Accountant self-reconciliation.")
    public ExportRunView approve(
        @PathVariable Long id,
        @Validated @RequestBody(required = false) ApproveExportRunRequest body) {
        return service.approveRun(id, body);
    }

    @GetMapping("/{id}/download")
    @RequirePermission(area = Area.INVOICES_PAYMENTS, action = Action.READ)
    @Operation(summary = "Download the exported CSV or JSON file for a completed run")
    public ResponseEntity<byte[]> download(
        @PathVariable Long id,
        @RequestParam(required = false) String format) {
        AccountingExportFileBuilder.RenderedFile file = service.download(id, format);
        ContentDisposition disposition = ContentDisposition.attachment()
            .filename(file.fileName(), StandardCharsets.UTF_8)
            .build();
        return ResponseEntity.ok()
            .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
            .header("X-Content-Type-Options", "nosniff")
            .contentType(MediaType.parseMediaType(file.contentType()))
            .contentLength(file.content().length)
            .body(file.content());
    }
}
