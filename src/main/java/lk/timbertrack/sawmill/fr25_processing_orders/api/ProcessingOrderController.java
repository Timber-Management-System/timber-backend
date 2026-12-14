package lk.timbertrack.sawmill.fr25_processing_orders.api;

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
import lk.timbertrack.sawmill.fr25_processing_orders.api.dto.PlannedOutputRequest;
import lk.timbertrack.sawmill.fr25_processing_orders.api.dto.PlannedOutputResponse;
import lk.timbertrack.sawmill.fr25_processing_orders.api.dto.ProcessingInputRequest;
import lk.timbertrack.sawmill.fr25_processing_orders.api.dto.ProcessingInputResponse;
import lk.timbertrack.sawmill.fr25_processing_orders.api.dto.ProcessingOrderRequest;
import lk.timbertrack.sawmill.fr25_processing_orders.api.dto.ProcessingOrderResponse;
import lk.timbertrack.sawmill.fr25_processing_orders.service.ProcessingOrderService;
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
 * FR-25 Processing orders: REST endpoints for sawmill.processing_orders.
 * Controllers only translate HTTP to service calls. No business logic and no repositories here.
 * There is no DELETE endpoint on purpose (BR-09): records are cancelled, voided or adjusted instead.
 */
@RestController
@RequestMapping(ApiPaths.V1 + "/sawmill/processing-orders")
@Tag(name = "FR-25 Processing orders")
public class ProcessingOrderController {

    private final ProcessingOrderService service;

    public ProcessingOrderController(ProcessingOrderService service) {
        this.service = service;
    }

    @GetMapping
    @RequirePermission(area = Area.PRODUCTION, action = Action.READ)
    @Operation(summary = "List processing orders", description = "1-based paging: page, pageSize (max 100), sort=field,asc|desc, q=search text, and any filter field as a query parameter.")
    public PageResponse<ProcessingOrderResponse> list(@ParameterObject PageQuery page, @RequestParam Map<String, String> params) {
        return service.list(page, params);
    }

    @GetMapping("/{id}")
    @RequirePermission(area = Area.PRODUCTION, action = Action.READ)
    @Operation(summary = "Get one processing order")
    public ProcessingOrderResponse get(@PathVariable Long id) {
        return service.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @RequirePermission(area = Area.PRODUCTION, action = Action.CREATE)
    @Operation(summary = "Create a processing order", description = "Send an Idempotency-Key header (UUID) so a retried request does not create a second row.")
    public ProcessingOrderResponse create(@Validated(OnCreate.class) @RequestBody ProcessingOrderRequest request) {
        return service.create(request);
    }

    @PutMapping("/{id}")
    @RequirePermission(area = Area.PRODUCTION, action = Action.UPDATE)
    @Operation(summary = "Update a processing order", description = "Only non-null fields change. version must match (409 VERSION_CONFLICT if someone saved first).")
    public ProcessingOrderResponse update(@PathVariable Long id, @Validated(OnUpdate.class) @RequestBody ProcessingOrderRequest request) {
        return service.update(id, request);
    }

    @PostMapping("/{id}/release")
    @RequirePermission(area = Area.PRODUCTION, action = Action.APPROVE)
    @Operation(summary = "Release the order to the floor")
    public ProcessingOrderResponse release(@PathVariable Long id, @Validated @RequestBody ActionRequest body) {
        return service.release(id, body);
    }

    @PostMapping("/{id}/start")
    @RequirePermission(area = Area.PRODUCTION, action = Action.UPDATE)
    @Operation(summary = "Start processing")
    public ProcessingOrderResponse start(@PathVariable Long id, @Validated @RequestBody ActionRequest body) {
        return service.start(id, body);
    }

    @PostMapping("/{id}/complete")
    @RequirePermission(area = Area.PRODUCTION, action = Action.UPDATE)
    @Operation(summary = "Complete the order")
    public ProcessingOrderResponse complete(@PathVariable Long id, @Validated @RequestBody ActionRequest body) {
        return service.complete(id, body);
    }

    @PostMapping("/{id}/cancel")
    @RequirePermission(area = Area.PRODUCTION, action = Action.APPROVE)
    @Operation(summary = "Cancel the order")
    public ProcessingOrderResponse cancel(@PathVariable Long id, @Validated @RequestBody ActionRequest body) {
        return service.cancel(id, body);
    }

    @GetMapping("/{id}/inputs")
    @RequirePermission(area = Area.PRODUCTION, action = Action.READ)
    @Operation(summary = "List the inputs of one processing order")
    public List<ProcessingInputResponse> listInputs(@PathVariable Long id) {
        return service.listInputs(id);
    }

    @PostMapping("/{id}/inputs")
    @ResponseStatus(HttpStatus.CREATED)
    @RequirePermission(area = Area.PRODUCTION, action = Action.UPDATE)
    @Operation(summary = "Add a row to the inputs of one processing order")
    public ProcessingInputResponse addProcessingInput(@PathVariable Long id, @Validated(OnCreate.class) @RequestBody ProcessingInputRequest request) {
        return service.addProcessingInput(id, request);
    }

    @GetMapping("/{id}/planned-outputs")
    @RequirePermission(area = Area.PRODUCTION, action = Action.READ)
    @Operation(summary = "List the planned-outputs of one processing order")
    public List<PlannedOutputResponse> listPlannedOutputs(@PathVariable Long id) {
        return service.listPlannedOutputs(id);
    }

    @PostMapping("/{id}/planned-outputs")
    @ResponseStatus(HttpStatus.CREATED)
    @RequirePermission(area = Area.PRODUCTION, action = Action.UPDATE)
    @Operation(summary = "Add a row to the planned-outputs of one processing order")
    public PlannedOutputResponse addPlannedOutput(@PathVariable Long id, @Validated(OnCreate.class) @RequestBody PlannedOutputRequest request) {
        return service.addPlannedOutput(id, request);
    }
}
