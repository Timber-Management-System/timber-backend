package lk.timbertrack.inventory.fr32_stock_take_alerts.api;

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
import lk.timbertrack.inventory.fr32_stock_take_alerts.api.dto.StockTakeCountRequest;
import lk.timbertrack.inventory.fr32_stock_take_alerts.api.dto.StockTakeCountResponse;
import lk.timbertrack.inventory.fr32_stock_take_alerts.api.dto.StockTakeRequest;
import lk.timbertrack.inventory.fr32_stock_take_alerts.api.dto.StockTakeResponse;
import lk.timbertrack.inventory.fr32_stock_take_alerts.service.StockTakeService;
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
 * FR-32 Stock take and alerts: REST endpoints for inventory.stock_take_sessions.
 * Controllers only translate HTTP to service calls. No business logic and no repositories here.
 * There is no DELETE endpoint on purpose (BR-09): records are cancelled, voided or adjusted instead.
 */
@RestController
@RequestMapping(ApiPaths.V1 + "/inventory/stock-take/records")
@Tag(name = "FR-32 Stock take and alerts")
public class StockTakeController {

    private final StockTakeService service;

    public StockTakeController(StockTakeService service) {
        this.service = service;
    }

    @GetMapping
    @RequirePermission(area = Area.INVENTORY, action = Action.READ)
    @Operation(summary = "List stock take sessions", description = "1-based paging: page, pageSize (max 100), sort=field,asc|desc, q=search text, and any filter field as a query parameter.")
    public PageResponse<StockTakeResponse> list(@ParameterObject PageQuery page, @RequestParam Map<String, String> params) {
        return service.list(page, params);
    }

    @GetMapping("/{id}")
    @RequirePermission(area = Area.INVENTORY, action = Action.READ)
    @Operation(summary = "Get one stock take session")
    public StockTakeResponse get(@PathVariable Long id) {
        return service.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @RequirePermission(area = Area.INVENTORY, action = Action.CREATE)
    @Operation(summary = "Create a stock take session", description = "Send an Idempotency-Key header (UUID) so a retried request does not create a second row.")
    public StockTakeResponse create(@Validated(OnCreate.class) @RequestBody StockTakeRequest request) {
        return service.create(request);
    }

    @PutMapping("/{id}")
    @RequirePermission(area = Area.INVENTORY, action = Action.UPDATE)
    @Operation(summary = "Update a stock take session", description = "Only non-null fields change. version must match (409 VERSION_CONFLICT if someone saved first).")
    public StockTakeResponse update(@PathVariable Long id, @Validated(OnUpdate.class) @RequestBody StockTakeRequest request) {
        return service.update(id, request);
    }

    @PostMapping("/{id}/submit")
    @RequirePermission(area = Area.INVENTORY, action = Action.UPDATE)
    @Operation(summary = "Submit the counts")
    public StockTakeResponse submit(@PathVariable Long id, @Validated @RequestBody ActionRequest body) {
        return service.submit(id, body);
    }

    @PostMapping("/{id}/approve")
    @RequirePermission(area = Area.INVENTORY, action = Action.APPROVE)
    @Operation(summary = "Approve: create a stock adjustment for each variance (BR-09)")
    public StockTakeResponse approve(@PathVariable Long id, @Validated @RequestBody ActionRequest body) {
        return service.approve(id, body);
    }

    @GetMapping("/{id}/counts")
    @RequirePermission(area = Area.INVENTORY, action = Action.READ)
    @Operation(summary = "List the counts of one stock take session")
    public List<StockTakeCountResponse> listCounts(@PathVariable Long id) {
        return service.listCounts(id);
    }

    @PostMapping("/{id}/counts")
    @ResponseStatus(HttpStatus.CREATED)
    @RequirePermission(area = Area.INVENTORY, action = Action.UPDATE)
    @Operation(summary = "Add a row to the counts of one stock take session")
    public StockTakeCountResponse addStockTakeCount(@PathVariable Long id, @Validated(OnCreate.class) @RequestBody StockTakeCountRequest request) {
        return service.addStockTakeCount(id, request);
    }
}
