package lk.timbertrack.procurement.fr44_suppliers_purchase_orders.api;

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
import lk.timbertrack.procurement.fr44_suppliers_purchase_orders.api.dto.PurchaseOrderLineRequest;
import lk.timbertrack.procurement.fr44_suppliers_purchase_orders.api.dto.PurchaseOrderLineResponse;
import lk.timbertrack.procurement.fr44_suppliers_purchase_orders.api.dto.PurchaseOrderRequest;
import lk.timbertrack.procurement.fr44_suppliers_purchase_orders.api.dto.PurchaseOrderResponse;
import lk.timbertrack.procurement.fr44_suppliers_purchase_orders.service.PurchaseOrderService;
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
 * FR-44 Suppliers and purchase orders: REST endpoints for procurement.purchase_orders.
 * Controllers only translate HTTP to service calls. No business logic and no repositories here.
 * There is no DELETE endpoint on purpose (BR-09): records are cancelled, voided or adjusted instead.
 */
@RestController
@RequestMapping(ApiPaths.V1 + "/procurement/purchase-orders")
@Tag(name = "FR-44 Suppliers and purchase orders")
public class PurchaseOrderController {

    private final PurchaseOrderService service;

    public PurchaseOrderController(PurchaseOrderService service) {
        this.service = service;
    }

    @GetMapping
    @RequirePermission(area = Area.PROCUREMENT, action = Action.READ)
    @Operation(summary = "List purchase orders", description = "1-based paging: page, pageSize (max 100), sort=field,asc|desc, q=search text, and any filter field as a query parameter.")
    public PageResponse<PurchaseOrderResponse> list(@ParameterObject PageQuery page, @RequestParam Map<String, String> params) {
        return service.list(page, params);
    }

    @GetMapping("/{id}")
    @RequirePermission(area = Area.PROCUREMENT, action = Action.READ)
    @Operation(summary = "Get one purchase order")
    public PurchaseOrderResponse get(@PathVariable Long id) {
        return service.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @RequirePermission(area = Area.PROCUREMENT, action = Action.CREATE)
    @Operation(summary = "Create a purchase order", description = "Send an Idempotency-Key header (UUID) so a retried request does not create a second row.")
    public PurchaseOrderResponse create(@Validated(OnCreate.class) @RequestBody PurchaseOrderRequest request) {
        return service.create(request);
    }

    @PutMapping("/{id}")
    @RequirePermission(area = Area.PROCUREMENT, action = Action.UPDATE)
    @Operation(summary = "Update a purchase order", description = "Only non-null fields change. version must match (409 VERSION_CONFLICT if someone saved first).")
    public PurchaseOrderResponse update(@PathVariable Long id, @Validated(OnUpdate.class) @RequestBody PurchaseOrderRequest request) {
        return service.update(id, request);
    }

    @PostMapping("/{id}/submit")
    @RequirePermission(area = Area.PROCUREMENT, action = Action.UPDATE)
    @Operation(summary = "Send for approval")
    public PurchaseOrderResponse submit(@PathVariable Long id, @Validated @RequestBody ActionRequest body) {
        return service.submit(id, body);
    }

    @PostMapping("/{id}/approve")
    @RequirePermission(area = Area.PROCUREMENT, action = Action.APPROVE)
    @Operation(summary = "Approve the PO")
    public PurchaseOrderResponse approve(@PathVariable Long id, @Validated @RequestBody ActionRequest body) {
        return service.approve(id, body);
    }

    @PostMapping("/{id}/cancel")
    @RequirePermission(area = Area.PROCUREMENT, action = Action.APPROVE)
    @Operation(summary = "Cancel the PO")
    public PurchaseOrderResponse cancel(@PathVariable Long id, @Validated @RequestBody ActionRequest body) {
        return service.cancel(id, body);
    }

    @GetMapping("/{id}/lines")
    @RequirePermission(area = Area.PROCUREMENT, action = Action.READ)
    @Operation(summary = "List the lines of one purchase order")
    public List<PurchaseOrderLineResponse> listLines(@PathVariable Long id) {
        return service.listLines(id);
    }

    @PostMapping("/{id}/lines")
    @ResponseStatus(HttpStatus.CREATED)
    @RequirePermission(area = Area.PROCUREMENT, action = Action.UPDATE)
    @Operation(summary = "Add a row to the lines of one purchase order")
    public PurchaseOrderLineResponse addPurchaseOrderLine(@PathVariable Long id, @Validated(OnCreate.class) @RequestBody PurchaseOrderLineRequest request) {
        return service.addPurchaseOrderLine(id, request);
    }
}
