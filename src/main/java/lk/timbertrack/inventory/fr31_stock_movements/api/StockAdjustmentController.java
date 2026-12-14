package lk.timbertrack.inventory.fr31_stock_movements.api;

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
import lk.timbertrack.inventory.fr31_stock_movements.api.dto.StockAdjustmentRequest;
import lk.timbertrack.inventory.fr31_stock_movements.api.dto.StockAdjustmentResponse;
import lk.timbertrack.inventory.fr31_stock_movements.service.StockAdjustmentService;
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
 * FR-31 Stock movements and adjustments: REST endpoints for inventory.stock_adjustments.
 * Controllers only translate HTTP to service calls. No business logic and no repositories here.
 * There is no DELETE endpoint on purpose (BR-09): records are cancelled, voided or adjusted instead.
 */
@RestController
@RequestMapping(ApiPaths.V1 + "/inventory/stock-movements/adjustments")
@Tag(name = "FR-31 Stock movements and adjustments")
public class StockAdjustmentController {

    private final StockAdjustmentService service;

    public StockAdjustmentController(StockAdjustmentService service) {
        this.service = service;
    }

    @GetMapping
    @RequirePermission(area = Area.INVENTORY, action = Action.READ)
    @Operation(summary = "List stock adjustments", description = "1-based paging: page, pageSize (max 100), sort=field,asc|desc, q=search text, and any filter field as a query parameter.")
    public PageResponse<StockAdjustmentResponse> list(@ParameterObject PageQuery page, @RequestParam Map<String, String> params) {
        return service.list(page, params);
    }

    @GetMapping("/{id}")
    @RequirePermission(area = Area.INVENTORY, action = Action.READ)
    @Operation(summary = "Get one stock adjustment")
    public StockAdjustmentResponse get(@PathVariable Long id) {
        return service.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @RequirePermission(area = Area.INVENTORY, action = Action.CREATE)
    @Operation(summary = "Create a stock adjustment", description = "Send an Idempotency-Key header (UUID) so a retried request does not create a second row.")
    public StockAdjustmentResponse create(@Validated(OnCreate.class) @RequestBody StockAdjustmentRequest request) {
        return service.create(request);
    }

    @PutMapping("/{id}")
    @RequirePermission(area = Area.INVENTORY, action = Action.UPDATE)
    @Operation(summary = "Update a stock adjustment", description = "Only non-null fields change. version must match (409 VERSION_CONFLICT if someone saved first).")
    public StockAdjustmentResponse update(@PathVariable Long id, @Validated(OnUpdate.class) @RequestBody StockAdjustmentRequest request) {
        return service.update(id, request);
    }

    @PostMapping("/{id}/approve")
    @RequirePermission(area = Area.INVENTORY, action = Action.APPROVE)
    @Operation(summary = "Approve the adjustment")
    public StockAdjustmentResponse approve(@PathVariable Long id, @Validated @RequestBody ActionRequest body) {
        return service.approve(id, body);
    }

    @PostMapping("/{id}/reject")
    @RequirePermission(area = Area.INVENTORY, action = Action.APPROVE)
    @Operation(summary = "Reject the adjustment")
    public StockAdjustmentResponse reject(@PathVariable Long id, @Validated @RequestBody ActionRequest body) {
        return service.reject(id, body);
    }
}
