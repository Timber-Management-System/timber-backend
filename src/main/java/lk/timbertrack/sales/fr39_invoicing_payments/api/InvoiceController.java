package lk.timbertrack.sales.fr39_invoicing_payments.api;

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
import lk.timbertrack.sales.fr39_invoicing_payments.api.dto.InvoiceLineRequest;
import lk.timbertrack.sales.fr39_invoicing_payments.api.dto.InvoiceLineResponse;
import lk.timbertrack.sales.fr39_invoicing_payments.api.dto.InvoiceRequest;
import lk.timbertrack.sales.fr39_invoicing_payments.api.dto.InvoiceResponse;
import lk.timbertrack.sales.fr39_invoicing_payments.service.InvoiceService;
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
 * FR-39 Invoicing and payments: REST endpoints for sales.invoices.
 * Controllers only translate HTTP to service calls. No business logic and no repositories here.
 * There is no DELETE endpoint on purpose (BR-09): records are cancelled, voided or adjusted instead.
 */
@RestController
@RequestMapping(ApiPaths.V1 + "/sales/invoices")
@Tag(name = "FR-39 Invoicing and payments")
public class InvoiceController {

    private final InvoiceService service;

    public InvoiceController(InvoiceService service) {
        this.service = service;
    }

    @GetMapping
    @RequirePermission(area = Area.INVOICES_PAYMENTS, action = Action.READ)
    @Operation(summary = "List invoices", description = "1-based paging: page, pageSize (max 100), sort=field,asc|desc, q=search text, and any filter field as a query parameter.")
    public PageResponse<InvoiceResponse> list(@ParameterObject PageQuery page, @RequestParam Map<String, String> params) {
        return service.list(page, params);
    }

    @GetMapping("/{id}")
    @RequirePermission(area = Area.INVOICES_PAYMENTS, action = Action.READ)
    @Operation(summary = "Get one invoice")
    public InvoiceResponse get(@PathVariable Long id) {
        return service.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @RequirePermission(area = Area.INVOICES_PAYMENTS, action = Action.CREATE)
    @Operation(summary = "Create a invoice", description = "Send an Idempotency-Key header (UUID) so a retried request does not create a second row.")
    public InvoiceResponse create(@Validated(OnCreate.class) @RequestBody InvoiceRequest request) {
        return service.create(request);
    }

    @PutMapping("/{id}")
    @RequirePermission(area = Area.INVOICES_PAYMENTS, action = Action.UPDATE)
    @Operation(summary = "Update a invoice", description = "Only non-null fields change. version must match (409 VERSION_CONFLICT if someone saved first).")
    public InvoiceResponse update(@PathVariable Long id, @Validated(OnUpdate.class) @RequestBody InvoiceRequest request) {
        return service.update(id, request);
    }

    @PostMapping("/{id}/issue")
    @RequirePermission(area = Area.INVOICES_PAYMENTS, action = Action.APPROVE)
    @Operation(summary = "Issue the invoice (totals become read-only)")
    public InvoiceResponse issue(@PathVariable Long id, @Validated @RequestBody ActionRequest body) {
        return service.issue(id, body);
    }

    @PostMapping("/{id}/void")
    @RequirePermission(area = Area.INVOICES_PAYMENTS, action = Action.APPROVE)
    @Operation(summary = "Void with a reason (store it in void_reason)")
    public InvoiceResponse voidRecord(@PathVariable Long id, @Validated @RequestBody ActionRequest body) {
        return service.voidRecord(id, body);
    }

    @GetMapping("/{id}/lines")
    @RequirePermission(area = Area.INVOICES_PAYMENTS, action = Action.READ)
    @Operation(summary = "List the lines of one invoice")
    public List<InvoiceLineResponse> listLines(@PathVariable Long id) {
        return service.listLines(id);
    }

    @PostMapping("/{id}/lines")
    @ResponseStatus(HttpStatus.CREATED)
    @RequirePermission(area = Area.INVOICES_PAYMENTS, action = Action.UPDATE)
    @Operation(summary = "Add a row to the lines of one invoice")
    public InvoiceLineResponse addInvoiceLine(@PathVariable Long id, @Validated(OnCreate.class) @RequestBody InvoiceLineRequest request) {
        return service.addInvoiceLine(id, request);
    }
}
