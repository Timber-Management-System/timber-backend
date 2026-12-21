package lk.timbertrack.felling.fr16_felled_trees.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.Map;
import lk.timbertrack.core.security.Action;
import lk.timbertrack.core.security.Area;
import lk.timbertrack.core.security.RequirePermission;
import lk.timbertrack.core.web.ApiPaths;
import lk.timbertrack.core.web.PageQuery;
import lk.timbertrack.core.web.PageResponse;
import lk.timbertrack.felling.fr16_felled_trees.api.dto.FelledTreeInput;
import lk.timbertrack.felling.fr16_felled_trees.api.dto.FelledTreeView;
import lk.timbertrack.felling.fr16_felled_trees.api.dto.ReasonRequest;
import lk.timbertrack.felling.fr16_felled_trees.service.FelledTreeRecordService;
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
 * FR-16 Felled trees: the endpoints the felled trees page uses (see FelledTreeRecordService).
 * There is no DELETE endpoint on purpose (BR-09): a mistake is corrected with a reason or voided.
 */
@RestController
@RequestMapping(ApiPaths.V1 + "/felling/felled-trees")
@Tag(name = "FR-16 Felled trees")
public class FelledTreeController {

    private final FelledTreeRecordService service;

    public FelledTreeController(FelledTreeRecordService service) {
        this.service = service;
    }

    @GetMapping
    @RequirePermission(area = Area.TREES_FELLING, action = Action.READ)
    @Operation(summary = "List felled trees", description = "Newest felling first. Filters: q, status, siteLotId, treeRecordId, workOrderId, "
            + "from, to. sort=fellingDate|recordId|volumeM3|status|treeId,asc|desc.")
    public PageResponse<FelledTreeView> list(@ParameterObject PageQuery page, @RequestParam Map<String, String> params) {
        return service.list(page, params);
    }

    @GetMapping("/{id}")
    @RequirePermission(area = Area.TREES_FELLING, action = Action.READ)
    @Operation(summary = "Get one felled tree with its history")
    public FelledTreeView get(@PathVariable Long id) {
        return service.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @RequirePermission(area = Area.TREES_FELLING, action = Action.CREATE)
    @Operation(summary = "Record a felled tree", description = "Takes the volume from the lot's permit quota (FR-06, BR-01) and marks the "
            + "tree FELLED. Send an Idempotency-Key header (UUID) so a retried request does not record it twice.")
    public FelledTreeView create(@Validated @RequestBody FelledTreeInput request) {
        return service.create(request);
    }

    @PutMapping("/{id}")
    @RequirePermission(area = Area.TREES_FELLING, action = Action.UPDATE)
    @Operation(summary = "Correct a felled tree", description = "Needs a reason (10+ characters). A bigger volume takes the extra from the "
            + "permit quota.")
    public FelledTreeView correct(@PathVariable Long id, @Validated @RequestBody FelledTreeInput request) {
        return service.correct(id, request);
    }

    @PostMapping("/{id}/void")
    @RequirePermission(area = Area.TREES_FELLING, action = Action.UPDATE)
    @Operation(summary = "Void a felled tree recorded by mistake", description = "Needs a reason (10+ characters). The tree can be felled "
            + "again; its logs must be voided first (409 HAS_LOGS).")
    public FelledTreeView voidRecord(@PathVariable Long id, @Validated @RequestBody ReasonRequest request) {
        return service.voidRecord(id, request.reason());
    }
}
