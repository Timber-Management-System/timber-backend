package lk.timbertrack.site.fr11_tree_survey.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.Map;
import lk.timbertrack.core.security.Action;
import lk.timbertrack.core.security.Area;
import lk.timbertrack.core.security.RequirePermission;
import lk.timbertrack.core.web.ApiPaths;
import lk.timbertrack.core.web.OnCreate;
import lk.timbertrack.core.web.OnUpdate;
import lk.timbertrack.core.web.PageQuery;
import lk.timbertrack.core.web.PageResponse;
import lk.timbertrack.site.fr11_tree_survey.api.dto.TreeRequest;
import lk.timbertrack.site.fr11_tree_survey.api.dto.TreeResponse;
import lk.timbertrack.site.fr11_tree_survey.service.TreeService;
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
 * FR-11 Tree survey: REST endpoints for site.trees.
 * Controllers only translate HTTP to service calls. No business logic and no repositories here.
 * There is no DELETE endpoint on purpose (BR-09): records are cancelled, voided or adjusted instead.
 */
@RestController
@RequestMapping(ApiPaths.V1 + "/site-tree/trees")
@Tag(name = "FR-11 Tree survey")
public class TreeController {

    private final TreeService service;

    public TreeController(TreeService service) {
        this.service = service;
    }

    @GetMapping
    @RequirePermission(area = Area.TREES_FELLING, action = Action.READ)
    @Operation(summary = "List trees", description = "1-based paging: page, pageSize (max 100), sort=field,asc|desc, q=search text, and any filter field as a query parameter.")
    public PageResponse<TreeResponse> list(@ParameterObject PageQuery page, @RequestParam Map<String, String> params) {
        return service.list(page, params);
    }

    @GetMapping("/{id}")
    @RequirePermission(area = Area.TREES_FELLING, action = Action.READ)
    @Operation(summary = "Get one tree")
    public TreeResponse get(@PathVariable Long id) {
        return service.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @RequirePermission(area = Area.TREES_FELLING, action = Action.CREATE)
    @Operation(summary = "Create a tree", description = "Send an Idempotency-Key header (UUID) so a retried request does not create a second row.")
    public TreeResponse create(@Validated(OnCreate.class) @RequestBody TreeRequest request) {
        return service.create(request);
    }

    @PutMapping("/{id}")
    @RequirePermission(area = Area.TREES_FELLING, action = Action.UPDATE)
    @Operation(summary = "Update a tree", description = "Only non-null fields change. version must match (409 VERSION_CONFLICT if someone saved first).")
    public TreeResponse update(@PathVariable Long id, @Validated(OnUpdate.class) @RequestBody TreeRequest request) {
        return service.update(id, request);
    }
}
