package lk.timbertrack.sales.fr43_export_sales.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import java.util.Map;
import lk.timbertrack.core.security.Action;
import lk.timbertrack.core.security.Area;
import lk.timbertrack.core.security.RequirePermission;
import lk.timbertrack.core.web.ActionRequest;
import lk.timbertrack.core.web.ApiPaths;
import lk.timbertrack.core.web.OnCreate;
import lk.timbertrack.core.web.OnUpdate;
import lk.timbertrack.core.web.PageQuery;
import lk.timbertrack.core.web.PageResponse;
import lk.timbertrack.sales.fr43_export_sales.api.dto.ExportDocumentRequest;
import lk.timbertrack.sales.fr43_export_sales.api.dto.ExportDocumentResponse;
import lk.timbertrack.sales.fr43_export_sales.api.dto.ExportSaleRequest;
import lk.timbertrack.sales.fr43_export_sales.api.dto.ExportSaleResponse;
import lk.timbertrack.sales.fr43_export_sales.service.ExportSaleService;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * FR-43 Export sales: REST endpoints for the export sale records (sales.export_sales and its documents) with the
 * status steps of {@link ExportSaleService}. The export sales page works on /sales/export-sales
 * ({@link ExportSalePageController}). Controllers only translate HTTP to service calls. No business logic and no
 * repositories here. There is no DELETE endpoint on purpose (BR-09).
 */
@RestController
@RequestMapping(ApiPaths.V1 + "/sales/export-sales/records")
@Tag(name = "FR-43 Export sales")
public class ExportSaleController {

    private final ExportSaleService service;

    public ExportSaleController(ExportSaleService service) {
        this.service = service;
    }

    @GetMapping
    @RequirePermission(area = Area.CUSTOMERS_SALES, action = Action.READ)
    @Operation(summary = "List export sales", description = "1-based paging: page, pageSize (max 100), sort=field,asc|desc, q=search text, and any filter field as a query parameter.")
    public PageResponse<ExportSaleResponse> list(@ParameterObject PageQuery page, @RequestParam Map<String, String> params) {
        return service.list(page, params);
    }

    @GetMapping("/{id}")
    @RequirePermission(area = Area.CUSTOMERS_SALES, action = Action.READ)
    @Operation(summary = "Get one export sale")
    public ExportSaleResponse get(@PathVariable Long id) {
        return service.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @RequirePermission(area = Area.CUSTOMERS_SALES, action = Action.CREATE)
    @Operation(summary = "Create a export sale", description = "Send an Idempotency-Key header (UUID) so a retried request does not create a second row.")
    public ExportSaleResponse create(@Validated(OnCreate.class) @RequestBody ExportSaleRequest request) {
        return service.create(request);
    }

    @PutMapping("/{id}")
    @RequirePermission(area = Area.CUSTOMERS_SALES, action = Action.UPDATE)
    @Operation(summary = "Update a export sale", description = "Only non-null fields change. version must match (409 VERSION_CONFLICT if someone saved first).")
    public ExportSaleResponse update(@PathVariable Long id, @Validated(OnUpdate.class) @RequestBody ExportSaleRequest request) {
        return service.update(id, request);
    }

    @PostMapping("/{id}/submit-docs")
    @RequirePermission(area = Area.CUSTOMERS_SALES, action = Action.UPDATE)
    @Operation(summary = "Send the documents for checking")
    public ExportSaleResponse submitDocs(@PathVariable Long id, @Validated @RequestBody ActionRequest body) {
        return service.submitDocs(id, body);
    }

    @PostMapping("/{id}/docs-ready")
    @RequirePermission(area = Area.CUSTOMERS_SALES, action = Action.APPROVE)
    @Operation(summary = "BR-12: every required export document is VERIFIED")
    public ExportSaleResponse docsReady(@PathVariable Long id, @Validated @RequestBody ActionRequest body) {
        return service.docsReady(id, body);
    }

    @PostMapping("/{id}/request-revision")
    @RequirePermission(area = Area.CUSTOMERS_SALES, action = Action.APPROVE)
    @Operation(summary = "Send back for corrections")
    public ExportSaleResponse requestRevision(@PathVariable Long id, @Validated @RequestBody ActionRequest body) {
        return service.requestRevision(id, body);
    }

    @PostMapping("/{id}/dispatch")
    @RequirePermission(area = Area.CUSTOMERS_SALES, action = Action.UPDATE)
    @Operation(summary = "Ship the container")
    public ExportSaleResponse dispatch(@PathVariable Long id, @Validated @RequestBody ActionRequest body) {
        return service.dispatch(id, body);
    }

    @PostMapping("/{id}/cancel")
    @RequirePermission(area = Area.CUSTOMERS_SALES, action = Action.APPROVE)
    @Operation(summary = "Cancel the export sale")
    public ExportSaleResponse cancel(@PathVariable Long id, @Validated @RequestBody ActionRequest body) {
        return service.cancel(id, body);
    }

    @GetMapping("/{id}/documents")
    @RequirePermission(area = Area.CUSTOMERS_SALES, action = Action.READ)
    @Operation(summary = "List the documents of one export sale")
    public List<ExportDocumentResponse> listDocuments(@PathVariable Long id) {
        return service.listDocuments(id);
    }

    @PostMapping("/{id}/documents")
    @ResponseStatus(HttpStatus.CREATED)
    @RequirePermission(area = Area.CUSTOMERS_SALES, action = Action.UPDATE)
    @Operation(summary = "Add a row to the documents of one export sale")
    public ExportDocumentResponse addExportDocument(@PathVariable Long id, @Validated(OnCreate.class) @RequestBody ExportDocumentRequest request) {
        return service.addExportDocument(id, request);
    }
}
