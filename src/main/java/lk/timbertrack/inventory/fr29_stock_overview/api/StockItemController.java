package lk.timbertrack.inventory.fr29_stock_overview.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.Map;
import lk.timbertrack.core.security.Action;
import lk.timbertrack.core.security.Area;
import lk.timbertrack.core.security.RequirePermission;
import lk.timbertrack.core.web.ApiPaths;
import lk.timbertrack.core.web.OnCreate;
import lk.timbertrack.core.web.PageQuery;
import lk.timbertrack.core.web.PageResponse;
import lk.timbertrack.inventory.fr29_stock_overview.api.dto.StockItemRequest;
import lk.timbertrack.inventory.fr29_stock_overview.api.dto.StockItemResponse;
import lk.timbertrack.inventory.fr29_stock_overview.service.StockItemService;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.http.HttpStatus;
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
 * FR-29 Stock overview: REST endpoints for inventory.stock_items.
 * Controllers only translate HTTP to service calls. No business logic and no repositories here.
 * There is no DELETE endpoint on purpose (BR-09): records are cancelled, voided or adjusted instead.
 */
@RestController
@RequestMapping(ApiPaths.V1 + "/inventory/stock-overview")
@Tag(name = "FR-29 Stock overview")
public class StockItemController {

    private final StockItemService service;

    public StockItemController(StockItemService service) {
        this.service = service;
    }

    @GetMapping
    @RequirePermission(area = Area.INVENTORY, action = Action.READ)
    @Operation(summary = "List stock items", description = "1-based paging: page, pageSize (max 100), sort=field,asc|desc, q=search text, and any filter field as a query parameter.")
    public PageResponse<StockItemResponse> list(@ParameterObject PageQuery page, @RequestParam Map<String, String> params) {
        return service.list(page, params);
    }

    @GetMapping("/{id}")
    @RequirePermission(area = Area.INVENTORY, action = Action.READ)
    @Operation(summary = "Get one stock item")
    public StockItemResponse get(@PathVariable Long id) {
        return service.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @RequirePermission(area = Area.INVENTORY, action = Action.CREATE)
    @Operation(summary = "Create a stock item", description = "Send an Idempotency-Key header (UUID) so a retried request does not create a second row.")
    public StockItemResponse create(@Validated(OnCreate.class) @RequestBody StockItemRequest request) {
        return service.create(request);
    }
}
