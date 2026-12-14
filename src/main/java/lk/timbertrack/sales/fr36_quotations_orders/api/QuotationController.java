package lk.timbertrack.sales.fr36_quotations_orders.api;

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
import lk.timbertrack.sales.fr36_quotations_orders.api.dto.QuotationLineRequest;
import lk.timbertrack.sales.fr36_quotations_orders.api.dto.QuotationLineResponse;
import lk.timbertrack.sales.fr36_quotations_orders.api.dto.QuotationRequest;
import lk.timbertrack.sales.fr36_quotations_orders.api.dto.QuotationResponse;
import lk.timbertrack.sales.fr36_quotations_orders.service.QuotationService;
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
 * FR-36 Quotations and orders: REST endpoints for sales.quotations.
 * Controllers only translate HTTP to service calls. No business logic and no repositories here.
 * There is no DELETE endpoint on purpose (BR-09): records are cancelled, voided or adjusted instead.
 */
@RestController
@RequestMapping(ApiPaths.V1 + "/sales/quotations")
@Tag(name = "FR-36 Quotations and orders")
public class QuotationController {

    private final QuotationService service;

    public QuotationController(QuotationService service) {
        this.service = service;
    }

    @GetMapping
    @RequirePermission(area = Area.CUSTOMERS_SALES, action = Action.READ)
    @Operation(summary = "List quotations", description = "1-based paging: page, pageSize (max 100), sort=field,asc|desc, q=search text, and any filter field as a query parameter.")
    public PageResponse<QuotationResponse> list(@ParameterObject PageQuery page, @RequestParam Map<String, String> params) {
        return service.list(page, params);
    }

    @GetMapping("/{id}")
    @RequirePermission(area = Area.CUSTOMERS_SALES, action = Action.READ)
    @Operation(summary = "Get one quotation")
    public QuotationResponse get(@PathVariable Long id) {
        return service.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @RequirePermission(area = Area.CUSTOMERS_SALES, action = Action.CREATE)
    @Operation(summary = "Create a quotation", description = "Send an Idempotency-Key header (UUID) so a retried request does not create a second row.")
    public QuotationResponse create(@Validated(OnCreate.class) @RequestBody QuotationRequest request) {
        return service.create(request);
    }

    @PutMapping("/{id}")
    @RequirePermission(area = Area.CUSTOMERS_SALES, action = Action.UPDATE)
    @Operation(summary = "Update a quotation", description = "Only non-null fields change. version must match (409 VERSION_CONFLICT if someone saved first).")
    public QuotationResponse update(@PathVariable Long id, @Validated(OnUpdate.class) @RequestBody QuotationRequest request) {
        return service.update(id, request);
    }

    @PostMapping("/{id}/submit")
    @RequirePermission(area = Area.CUSTOMERS_SALES, action = Action.UPDATE)
    @Operation(summary = "Send for approval (needed when discount is above the price list max)")
    public QuotationResponse submit(@PathVariable Long id, @Validated @RequestBody ActionRequest body) {
        return service.submit(id, body);
    }

    @PostMapping("/{id}/approve")
    @RequirePermission(area = Area.CUSTOMERS_SALES, action = Action.APPROVE)
    @Operation(summary = "Approve the discount")
    public QuotationResponse approve(@PathVariable Long id, @Validated @RequestBody ActionRequest body) {
        return service.approve(id, body);
    }

    @PostMapping("/{id}/send")
    @RequirePermission(area = Area.CUSTOMERS_SALES, action = Action.UPDATE)
    @Operation(summary = "Mark as sent to the customer")
    public QuotationResponse send(@PathVariable Long id, @Validated @RequestBody ActionRequest body) {
        return service.send(id, body);
    }

    @PostMapping("/{id}/convert")
    @RequirePermission(area = Area.CUSTOMERS_SALES, action = Action.CREATE)
    @Operation(summary = "Convert an APPROVED or SENT quotation into a sales order (copy the lines, set CONVERTED)")
    public QuotationResponse convert(@PathVariable Long id, @Validated @RequestBody ActionRequest body) {
        return service.convert(id, body);
    }

    @GetMapping("/{id}/lines")
    @RequirePermission(area = Area.CUSTOMERS_SALES, action = Action.READ)
    @Operation(summary = "List the lines of one quotation")
    public List<QuotationLineResponse> listLines(@PathVariable Long id) {
        return service.listLines(id);
    }

    @PostMapping("/{id}/lines")
    @ResponseStatus(HttpStatus.CREATED)
    @RequirePermission(area = Area.CUSTOMERS_SALES, action = Action.UPDATE)
    @Operation(summary = "Add a row to the lines of one quotation")
    public QuotationLineResponse addQuotationLine(@PathVariable Long id, @Validated(OnCreate.class) @RequestBody QuotationLineRequest request) {
        return service.addQuotationLine(id, request);
    }
}
