package lk.timbertrack.felling.fr15_work_orders.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.time.LocalDate;
import java.util.List;
import lk.timbertrack.core.security.Action;
import lk.timbertrack.core.security.Area;
import lk.timbertrack.core.security.RequirePermission;
import lk.timbertrack.core.web.ApiPaths;
import lk.timbertrack.core.web.PageQuery;
import lk.timbertrack.core.web.PageResponse;
import lk.timbertrack.felling.fr15_work_orders.api.dto.AddWorkOrderTreeRequest;
import lk.timbertrack.felling.fr15_work_orders.api.dto.WorkOrderFormOptions;
import lk.timbertrack.felling.fr15_work_orders.api.dto.WorkOrderInput;
import lk.timbertrack.felling.fr15_work_orders.api.dto.WorkOrderNoteRequest;
import lk.timbertrack.felling.fr15_work_orders.api.dto.WorkOrderTreeView;
import lk.timbertrack.felling.fr15_work_orders.api.dto.WorkOrderView;
import lk.timbertrack.felling.fr15_work_orders.service.WorkOrderService;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.format.annotation.DateTimeFormat;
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

/** FR-15 felling work orders (screen S-04.1). No delete (BR-09): an order is cancelled with a reason. */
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
    @Operation(summary = "List work orders", description = "Newest scheduled date first. q, status, teamId, siteLotId, from / to.")
    public PageResponse<WorkOrderView> list(@ParameterObject PageQuery page, @RequestParam(required = false) String status,
            @RequestParam(required = false) String teamId, @RequestParam(required = false) Long siteLotId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return service.list(page, status, teamId, siteLotId, from, to);
    }

    @GetMapping("/form-options")
    @RequirePermission(area = Area.TREES_FELLING, action = Action.READ)
    @Operation(summary = "Lots (with their permit), teams, coordinators and equipment for the form")
    public WorkOrderFormOptions formOptions() {
        return service.formOptions();
    }

    @GetMapping("/{id}")
    @RequirePermission(area = Area.TREES_FELLING, action = Action.READ)
    @Operation(summary = "One work order with its equipment and history")
    public WorkOrderView get(@PathVariable Long id) {
        return service.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @RequirePermission(area = Area.TREES_FELLING, action = Action.CREATE)
    @Operation(summary = "Plan a work order", description = "BR-06: the lot's permit must be ACTIVE and not expired.")
    public WorkOrderView create(@Validated @RequestBody WorkOrderInput input) {
        return service.create(input);
    }

    @PutMapping("/{id}")
    @RequirePermission(area = Area.TREES_FELLING, action = Action.UPDATE)
    @Operation(summary = "Change a planned or running work order", description = "409 CLOSED, LOT_LOCKED, VERSION_CONFLICT.")
    public WorkOrderView update(@PathVariable Long id, @Validated @RequestBody WorkOrderInput input) {
        return service.update(id, input);
    }

    @PostMapping("/{id}/start")
    @RequirePermission(area = Area.TREES_FELLING, action = Action.UPDATE)
    @Operation(summary = "Start felling (PLANNED → IN_PROGRESS)", description = "BR-06: the permit must be ACTIVE and not expired.")
    public WorkOrderView start(@PathVariable Long id, @Validated @RequestBody(required = false) WorkOrderNoteRequest body) {
        return service.start(id, body == null ? null : body.note());
    }

    @PostMapping("/{id}/complete")
    @RequirePermission(area = Area.TREES_FELLING, action = Action.UPDATE)
    @Operation(summary = "Mark the work done (IN_PROGRESS → COMPLETED)")
    public WorkOrderView complete(@PathVariable Long id, @Validated @RequestBody(required = false) WorkOrderNoteRequest body) {
        return service.complete(id, body == null ? null : body.note());
    }

    @PostMapping("/{id}/cancel")
    @RequirePermission(area = Area.TREES_FELLING, action = Action.APPROVE)
    @Operation(summary = "Cancel with a reason (PLANNED / IN_PROGRESS → CANCELLED)", description = "note: reason of 10+ characters.")
    public WorkOrderView cancel(@PathVariable Long id, @Validated @RequestBody WorkOrderNoteRequest body) {
        return service.cancel(id, body.note());
    }

    @GetMapping("/{id}/trees")
    @RequirePermission(area = Area.TREES_FELLING, action = Action.READ)
    @Operation(summary = "Trees on the work order")
    public List<WorkOrderTreeView> trees(@PathVariable Long id) {
        return service.trees(id);
    }

    @PostMapping("/{id}/trees")
    @RequirePermission(area = Area.TREES_FELLING, action = Action.UPDATE)
    @Operation(summary = "Put an approved tree of the lot on the order", description = "409 TREE_ASSIGNED, TARGET_REACHED; 422 TREE_NOT_ON_LOT, TREE_NOT_APPROVED.")
    public List<WorkOrderTreeView> addTree(@PathVariable Long id, @Validated @RequestBody AddWorkOrderTreeRequest body) {
        return service.addTree(id, body.treeId());
    }
}
