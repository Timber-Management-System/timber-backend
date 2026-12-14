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
import lk.timbertrack.sales.fr36_quotations_orders.api.dto.SalesOrderLineRequest;
import lk.timbertrack.sales.fr36_quotations_orders.api.dto.SalesOrderLineResponse;
import lk.timbertrack.sales.fr36_quotations_orders.api.dto.SalesOrderRequest;
import lk.timbertrack.sales.fr36_quotations_orders.api.dto.SalesOrderResponse;
import lk.timbertrack.sales.fr36_quotations_orders.service.SalesOrderService;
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
 * FR-36 Quotations and orders: REST endpoints for sales.sales_orders.
 * Controllers only translate HTTP to service calls. No business logic and no repositories here.
 * There is no DELETE endpoint on purpose (BR-09): records are cancelled, voided or adjusted instead.
 */
@RestController
@RequestMapping(ApiPaths.V1 + "/sales/orders")
@Tag(name = "FR-36 Quotations and orders")
public class SalesOrderController {

    private final SalesOrderService service;

    public SalesOrderController(SalesOrderService service) {
        this.service = service;
    }

    @GetMapping
    @RequirePermission(area = Area.CUSTOMERS_SALES, action = Action.READ)
    @Operation(summary = "List sales orders", description = "1-based paging: page, pageSize (max 100), sort=field,asc|desc, q=search text, and any filter field as a query parameter.")
    public PageResponse<SalesOrderResponse> list(@ParameterObject PageQuery page, @RequestParam Map<String, String> params) {
        return service.list(page, params);
    }

    @GetMapping("/{id}")
    @RequirePermission(area = Area.CUSTOMERS_SALES, action = Action.READ)
    @Operation(summary = "Get one sales order")
    public SalesOrderResponse get(@PathVariable Long id) {
        return service.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @RequirePermission(area = Area.CUSTOMERS_SALES, action = Action.CREATE)
    @Operation(summary = "Create a sales order", description = "Send an Idempotency-Key header (UUID) so a retried request does not create a second row.")
    public SalesOrderResponse create(@Validated(OnCreate.class) @RequestBody SalesOrderRequest request) {
        return service.create(request);
    }

    @PutMapping("/{id}")
    @RequirePermission(area = Area.CUSTOMERS_SALES, action = Action.UPDATE)
    @Operation(summary = "Update a sales order", description = "Only non-null fields change. version must match (409 VERSION_CONFLICT if someone saved first).")
    public SalesOrderResponse update(@PathVariable Long id, @Validated(OnUpdate.class) @RequestBody SalesOrderRequest request) {
        return service.update(id, request);
    }

    @PostMapping("/{id}/confirm")
    @RequirePermission(area = Area.CUSTOMERS_SALES, action = Action.UPDATE)
    @Operation(summary = "Confirm: BR-08 credit limit / hold, BR-05 reserve stock for each line")
    public SalesOrderResponse confirm(@PathVariable Long id, @Validated @RequestBody ActionRequest body) {
        return service.confirm(id, body);
    }

    @PostMapping("/{id}/cancel")
    @RequirePermission(area = Area.CUSTOMERS_SALES, action = Action.APPROVE)
    @Operation(summary = "Cancel with a reason (store it in cancel_reason) and release reservations")
    public SalesOrderResponse cancel(@PathVariable Long id, @Validated @RequestBody ActionRequest body) {
        return service.cancel(id, body);
    }

    @GetMapping("/{id}/lines")
    @RequirePermission(area = Area.CUSTOMERS_SALES, action = Action.READ)
    @Operation(summary = "List the lines of one sales order")
    public List<SalesOrderLineResponse> listLines(@PathVariable Long id) {
        return service.listLines(id);
    }

    @PostMapping("/{id}/lines")
    @ResponseStatus(HttpStatus.CREATED)
    @RequirePermission(area = Area.CUSTOMERS_SALES, action = Action.UPDATE)
    @Operation(summary = "Add a row to the lines of one sales order")
    public SalesOrderLineResponse addSalesOrderLine(@PathVariable Long id, @Validated(OnCreate.class) @RequestBody SalesOrderLineRequest request) {
        return service.addSalesOrderLine(id, request);
    }
}
