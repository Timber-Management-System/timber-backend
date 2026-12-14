package lk.timbertrack.procurement.fr44_suppliers_purchase_orders.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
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
import lk.timbertrack.procurement.fr44_suppliers_purchase_orders.api.dto.SupplierRequest;
import lk.timbertrack.procurement.fr44_suppliers_purchase_orders.api.dto.SupplierResponse;
import lk.timbertrack.procurement.fr44_suppliers_purchase_orders.service.SupplierService;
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
 * FR-44 Suppliers and purchase orders: REST endpoints for procurement.suppliers.
 * Controllers only translate HTTP to service calls. No business logic and no repositories here.
 * There is no DELETE endpoint on purpose (BR-09): records are cancelled, voided or adjusted instead.
 */
@RestController
@RequestMapping(ApiPaths.V1 + "/procurement/suppliers")
@Tag(name = "FR-44 Suppliers and purchase orders")
public class SupplierController {

    private final SupplierService service;

    public SupplierController(SupplierService service) {
        this.service = service;
    }

    @GetMapping
    @RequirePermission(area = Area.PROCUREMENT, action = Action.READ)
    @Operation(summary = "List suppliers", description = "1-based paging: page, pageSize (max 100), sort=field,asc|desc, q=search text, and any filter field as a query parameter.")
    public PageResponse<SupplierResponse> list(@ParameterObject PageQuery page, @RequestParam Map<String, String> params) {
        return service.list(page, params);
    }

    @GetMapping("/{id}")
    @RequirePermission(area = Area.PROCUREMENT, action = Action.READ)
    @Operation(summary = "Get one supplier")
    public SupplierResponse get(@PathVariable Long id) {
        return service.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @RequirePermission(area = Area.PROCUREMENT, action = Action.CREATE)
    @Operation(summary = "Create a supplier", description = "Send an Idempotency-Key header (UUID) so a retried request does not create a second row.")
    public SupplierResponse create(@Validated(OnCreate.class) @RequestBody SupplierRequest request) {
        return service.create(request);
    }

    @PutMapping("/{id}")
    @RequirePermission(area = Area.PROCUREMENT, action = Action.UPDATE)
    @Operation(summary = "Update a supplier", description = "Only non-null fields change. version must match (409 VERSION_CONFLICT if someone saved first).")
    public SupplierResponse update(@PathVariable Long id, @Validated(OnUpdate.class) @RequestBody SupplierRequest request) {
        return service.update(id, request);
    }

    @PostMapping("/{id}/approve")
    @RequirePermission(area = Area.PROCUREMENT, action = Action.APPROVE)
    @Operation(summary = "Approve the supplier")
    public SupplierResponse approve(@PathVariable Long id, @Validated @RequestBody ActionRequest body) {
        return service.approve(id, body);
    }

    @PostMapping("/{id}/block")
    @RequirePermission(area = Area.PROCUREMENT, action = Action.APPROVE)
    @Operation(summary = "Block the supplier (store block_reason)")
    public SupplierResponse block(@PathVariable Long id, @Validated @RequestBody ActionRequest body) {
        return service.block(id, body);
    }
}
