package lk.timbertrack.site.fr10_site_lot.api;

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
import lk.timbertrack.site.fr10_site_lot.api.dto.LotRequest;
import lk.timbertrack.site.fr10_site_lot.api.dto.LotResponse;
import lk.timbertrack.site.fr10_site_lot.api.dto.SiteRequest;
import lk.timbertrack.site.fr10_site_lot.api.dto.SiteResponse;
import lk.timbertrack.site.fr10_site_lot.service.SiteService;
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
 * FR-10 Site and lot: REST endpoints for site.sites.
 * Controllers only translate HTTP to service calls. No business logic and no repositories here.
 * There is no DELETE endpoint on purpose (BR-09): records are cancelled, voided or adjusted instead.
 */
@RestController
@RequestMapping(ApiPaths.V1 + "/site-tree/sites")
@Tag(name = "FR-10 Site and lot")
public class SiteController {

    private final SiteService service;

    public SiteController(SiteService service) {
        this.service = service;
    }

    @GetMapping
    @RequirePermission(area = Area.TREES_FELLING, action = Action.READ)
    @Operation(summary = "List sites", description = "1-based paging: page, pageSize (max 100), sort=field,asc|desc, q=search text, and any filter field as a query parameter.")
    public PageResponse<SiteResponse> list(@ParameterObject PageQuery page, @RequestParam Map<String, String> params) {
        return service.list(page, params);
    }

    @GetMapping("/{id}")
    @RequirePermission(area = Area.TREES_FELLING, action = Action.READ)
    @Operation(summary = "Get one site")
    public SiteResponse get(@PathVariable Long id) {
        return service.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @RequirePermission(area = Area.TREES_FELLING, action = Action.CREATE)
    @Operation(summary = "Create a site", description = "Send an Idempotency-Key header (UUID) so a retried request does not create a second row.")
    public SiteResponse create(@Validated(OnCreate.class) @RequestBody SiteRequest request) {
        return service.create(request);
    }

    @PutMapping("/{id}")
    @RequirePermission(area = Area.TREES_FELLING, action = Action.UPDATE)
    @Operation(summary = "Update a site", description = "Only non-null fields change. version must match (409 VERSION_CONFLICT if someone saved first).")
    public SiteResponse update(@PathVariable Long id, @Validated(OnUpdate.class) @RequestBody SiteRequest request) {
        return service.update(id, request);
    }

    @PostMapping("/{id}/close")
    @RequirePermission(area = Area.TREES_FELLING, action = Action.APPROVE)
    @Operation(summary = "Close a site when work is finished")
    public SiteResponse close(@PathVariable Long id, @Validated @RequestBody ActionRequest body) {
        return service.close(id, body);
    }

    @GetMapping("/{id}/lots")
    @RequirePermission(area = Area.TREES_FELLING, action = Action.READ)
    @Operation(summary = "List the lots of one site")
    public List<LotResponse> listLots(@PathVariable Long id) {
        return service.listLots(id);
    }

    @PostMapping("/{id}/lots")
    @ResponseStatus(HttpStatus.CREATED)
    @RequirePermission(area = Area.TREES_FELLING, action = Action.UPDATE)
    @Operation(summary = "Add a row to the lots of one site")
    public LotResponse addLot(@PathVariable Long id, @Validated(OnCreate.class) @RequestBody LotRequest request) {
        return service.addLot(id, request);
    }
}
