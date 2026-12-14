package lk.timbertrack.felling.fr15_work_orders.api;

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
import lk.timbertrack.felling.fr15_work_orders.api.dto.WorkOrderEquipmentRequest;
import lk.timbertrack.felling.fr15_work_orders.api.dto.WorkOrderEquipmentResponse;
import lk.timbertrack.felling.fr15_work_orders.api.dto.WorkOrderEventRequest;
import lk.timbertrack.felling.fr15_work_orders.api.dto.WorkOrderEventResponse;
import lk.timbertrack.felling.fr15_work_orders.api.dto.WorkOrderRequest;
import lk.timbertrack.felling.fr15_work_orders.api.dto.WorkOrderResponse;
import lk.timbertrack.felling.fr15_work_orders.api.dto.WorkOrderTreeRequest;
import lk.timbertrack.felling.fr15_work_orders.api.dto.WorkOrderTreeResponse;
import lk.timbertrack.felling.fr15_work_orders.service.WorkOrderService;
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
 * FR-15 Work orders: REST endpoints for felling.work_orders.
 * Controllers only translate HTTP to service calls. No business logic and no repositories here.
 * There is no DELETE endpoint on purpose (BR-09): records are cancelled, voided or adjusted instead.
 */
@RestController
@RequestMapping(ApiPaths.V1 + "/felling/work-orders")
@Tag(name = "FR-15 Work orders")
public class WorkOrderController {

    private final WorkOrderService service;

    public WorkOrderController(WorkOrderService service) {
        this.service = service;
    }

    @GetMapping
    @RequirePermission(area = Area.TREES_FELLING, action = Action.READ)
    @Operation(summary = "List work orders", description = "1-based paging: page, pageSize (max 100), sort=field,asc|desc, q=search text, and any filter field as a query parameter.")
    public PageResponse<WorkOrderResponse> list(@ParameterObject PageQuery page, @RequestParam Map<String, String> params) {
        return service.list(page, params);
    }

    @GetMapping("/{id}")
    @RequirePermission(area = Area.TREES_FELLING, action = Action.READ)
    @Operation(summary = "Get one work order")
    public WorkOrderResponse get(@PathVariable Long id) {
        return service.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @RequirePermission(area = Area.TREES_FELLING, action = Action.CREATE)
    @Operation(summary = "Create a work order", description = "Send an Idempotency-Key header (UUID) so a retried request does not create a second row.")
    public WorkOrderResponse create(@Validated(OnCreate.class) @RequestBody WorkOrderRequest request) {
        return service.create(request);
    }

    @PutMapping("/{id}")
    @RequirePermission(area = Area.TREES_FELLING, action = Action.UPDATE)
    @Operation(summary = "Update a work order", description = "Only non-null fields change. version must match (409 VERSION_CONFLICT if someone saved first).")
    public WorkOrderResponse update(@PathVariable Long id, @Validated(OnUpdate.class) @RequestBody WorkOrderRequest request) {
        return service.update(id, request);
    }

    @PostMapping("/{id}/start")
    @RequirePermission(area = Area.TREES_FELLING, action = Action.UPDATE)
    @Operation(summary = "Start felling")
    public WorkOrderResponse start(@PathVariable Long id, @Validated @RequestBody ActionRequest body) {
        return service.start(id, body);
    }

    @PostMapping("/{id}/complete")
    @RequirePermission(area = Area.TREES_FELLING, action = Action.UPDATE)
    @Operation(summary = "Mark the work order complete")
    public WorkOrderResponse complete(@PathVariable Long id, @Validated @RequestBody ActionRequest body) {
        return service.complete(id, body);
    }

    @PostMapping("/{id}/cancel")
    @RequirePermission(area = Area.TREES_FELLING, action = Action.APPROVE)
    @Operation(summary = "Cancel with a reason")
    public WorkOrderResponse cancel(@PathVariable Long id, @Validated @RequestBody ActionRequest body) {
        return service.cancel(id, body);
    }

    @GetMapping("/{id}/trees")
    @RequirePermission(area = Area.TREES_FELLING, action = Action.READ)
    @Operation(summary = "List the trees of one work order")
    public List<WorkOrderTreeResponse> listTrees(@PathVariable Long id) {
        return service.listTrees(id);
    }

    @PostMapping("/{id}/trees")
    @ResponseStatus(HttpStatus.CREATED)
    @RequirePermission(area = Area.TREES_FELLING, action = Action.UPDATE)
    @Operation(summary = "Add a row to the trees of one work order")
    public WorkOrderTreeResponse addWorkOrderTree(@PathVariable Long id, @Validated(OnCreate.class) @RequestBody WorkOrderTreeRequest request) {
        return service.addWorkOrderTree(id, request);
    }

    @GetMapping("/{id}/equipment")
    @RequirePermission(area = Area.TREES_FELLING, action = Action.READ)
    @Operation(summary = "List the equipment of one work order")
    public List<WorkOrderEquipmentResponse> listEquipment(@PathVariable Long id) {
        return service.listEquipment(id);
    }

    @PostMapping("/{id}/equipment")
    @ResponseStatus(HttpStatus.CREATED)
    @RequirePermission(area = Area.TREES_FELLING, action = Action.UPDATE)
    @Operation(summary = "Add a row to the equipment of one work order")
    public WorkOrderEquipmentResponse addWorkOrderEquipment(@PathVariable Long id, @Validated(OnCreate.class) @RequestBody WorkOrderEquipmentRequest request) {
        return service.addWorkOrderEquipment(id, request);
    }

    @GetMapping("/{id}/events")
    @RequirePermission(area = Area.TREES_FELLING, action = Action.READ)
    @Operation(summary = "List the events of one work order")
    public List<WorkOrderEventResponse> listEvents(@PathVariable Long id) {
        return service.listEvents(id);
    }

    @PostMapping("/{id}/events")
    @ResponseStatus(HttpStatus.CREATED)
    @RequirePermission(area = Area.TREES_FELLING, action = Action.UPDATE)
    @Operation(summary = "Add a row to the events of one work order")
    public WorkOrderEventResponse addWorkOrderEvent(@PathVariable Long id, @Validated(OnCreate.class) @RequestBody WorkOrderEventRequest request) {
        return service.addWorkOrderEvent(id, request);
    }
}
