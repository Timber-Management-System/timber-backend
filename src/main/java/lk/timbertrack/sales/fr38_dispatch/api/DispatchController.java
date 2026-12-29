package lk.timbertrack.sales.fr38_dispatch.api;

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
import lk.timbertrack.sales.fr38_dispatch.api.dto.DispatchLineRequest;
import lk.timbertrack.sales.fr38_dispatch.api.dto.DispatchLineResponse;
import lk.timbertrack.sales.fr38_dispatch.api.dto.DispatchRequest;
import lk.timbertrack.sales.fr38_dispatch.api.dto.DispatchResponse;
import lk.timbertrack.sales.fr38_dispatch.service.DispatchService;
import lk.timbertrack.sales.fr38_dispatch.service.DispatchDeskService;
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
 * FR-38 Dispatch: REST endpoints for sales.dispatches.
 * Controllers only translate HTTP to service calls. No business logic and no repositories here.
 * There is no DELETE endpoint on purpose (BR-09): records are cancelled, voided or adjusted instead.
 */
@RestController
@RequestMapping(ApiPaths.V1 + "/sales/dispatches")
@Tag(name = "FR-38 Dispatch")
public class DispatchController {

    private final DispatchService service;
    private final DispatchDeskService desk;

    public DispatchController(DispatchService service, DispatchDeskService desk) {
        this.desk = desk;
        this.service = service;
    }

    @GetMapping
    @RequirePermission(area = Area.CUSTOMERS_SALES, action = Action.READ)
    @Operation(summary = "List dispatches", description = "1-based paging: page, pageSize (max 100), sort=field,asc|desc, q=search text, and any filter field as a query parameter.")
    public PageResponse<DispatchResponse> list(@ParameterObject PageQuery page, @RequestParam Map<String, String> params) {
        return service.list(page, params);
    }

    @GetMapping("/{id}")
    @RequirePermission(area = Area.CUSTOMERS_SALES, action = Action.READ)
    @Operation(summary = "Get one dispatch")
    public DispatchResponse get(@PathVariable Long id) {
        return service.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @RequirePermission(area = Area.CUSTOMERS_SALES, action = Action.CREATE)
    @Operation(summary = "Create a dispatch", description = "Send an Idempotency-Key header (UUID) so a retried request does not create a second row.")
    public DispatchResponse create(@Validated(OnCreate.class) @RequestBody DispatchRequest request) {
        return service.create(request);
    }

    @PutMapping("/{id}")
    @RequirePermission(area = Area.CUSTOMERS_SALES, action = Action.UPDATE)
    @Operation(summary = "Update a dispatch", description = "Only non-null fields change. version must match (409 VERSION_CONFLICT if someone saved first).")
    public DispatchResponse update(@PathVariable Long id, @Validated(OnUpdate.class) @RequestBody DispatchRequest request) {
        return service.update(id, request);
    }

    @PostMapping("/{id}/dispatch")
    @RequirePermission(area = Area.CUSTOMERS_SALES, action = Action.UPDATE)
    @Operation(summary = "Load and leave: BR-05 stock available, BR-08 credit OK, post an OUT movement per line")
    public DispatchResponse dispatch(@PathVariable Long id, @Validated @RequestBody ActionRequest body) {
        desk.dispatchStored(id);
        return service.get(id);
    }

    @PostMapping("/{id}/deliver")
    @RequirePermission(area = Area.CUSTOMERS_SALES, action = Action.UPDATE)
    @Operation(summary = "Record delivery (received_by, delivered_at)")
    public DispatchResponse deliver(@PathVariable Long id, @Validated @RequestBody ActionRequest body) {
        return service.deliver(id, body);
    }

    @PostMapping("/{id}/cancel")
    @RequirePermission(area = Area.CUSTOMERS_SALES, action = Action.APPROVE)
    @Operation(summary = "Cancel a scheduled dispatch")
    public DispatchResponse cancel(@PathVariable Long id, @Validated @RequestBody ActionRequest body) {
        return service.cancel(id, body);
    }

    @GetMapping("/{id}/lines")
    @RequirePermission(area = Area.CUSTOMERS_SALES, action = Action.READ)
    @Operation(summary = "List the lines of one dispatch")
    public List<DispatchLineResponse> listLines(@PathVariable Long id) {
        return service.listLines(id);
    }

    @PostMapping("/{id}/lines")
    @ResponseStatus(HttpStatus.CREATED)
    @RequirePermission(area = Area.CUSTOMERS_SALES, action = Action.UPDATE)
    @Operation(summary = "Add a row to the lines of one dispatch")
    public DispatchLineResponse addDispatchLine(@PathVariable Long id, @Validated(OnCreate.class) @RequestBody DispatchLineRequest request) {
        return service.addDispatchLine(id, request);
    }
}
