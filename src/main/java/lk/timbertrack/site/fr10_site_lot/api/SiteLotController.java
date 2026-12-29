package lk.timbertrack.site.fr10_site_lot.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lk.timbertrack.core.security.Action;
import lk.timbertrack.core.security.Area;
import lk.timbertrack.core.security.RequirePermission;
import lk.timbertrack.core.web.ApiPaths;
import lk.timbertrack.core.web.PageQuery;
import lk.timbertrack.core.web.PageResponse;
import lk.timbertrack.site.fr10_site_lot.api.dto.CloseLotRequest;
import lk.timbertrack.site.fr10_site_lot.api.dto.SiteLotFormOptions;
import lk.timbertrack.site.fr10_site_lot.api.dto.SiteLotInput;
import lk.timbertrack.site.fr10_site_lot.api.dto.SiteLotView;
import lk.timbertrack.site.fr10_site_lot.service.SiteLotService;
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

/** FR-10 sites and lots (screens S-03.1, S-03.2, S-03.8). One row per lot. No delete (BR-09): a lot is closed instead. */
@RestController
@RequestMapping(ApiPaths.V1 + "/site-tree/site-lots")
@Tag(name = "FR-10 Site and lot")
public class SiteLotController {

    private final SiteLotService service;

    public SiteLotController(SiteLotService service) {
        this.service = service;
    }

    @GetMapping
    @RequirePermission(area = Area.TREES_FELLING, action = Action.READ)
    @Operation(summary = "List lots", description = "q = site, lot, owner or district. Filters: district, ownershipType, permit, "
            + "status (ACTIVE, SURVEY_PENDING, QUOTA_USED, CLOSED).")
    public PageResponse<SiteLotView> list(@ParameterObject PageQuery page, @RequestParam(required = false) String district,
            @RequestParam(required = false) String ownershipType, @RequestParam(required = false) String permit,
            @RequestParam(required = false) String status) {
        return service.list(page, district, ownershipType, permit, status);
    }

    @GetMapping("/form-options")
    @RequirePermission(area = Area.TREES_FELLING, action = Action.READ)
    @Operation(summary = "Districts and the felling permits a lot can be linked to")
    public SiteLotFormOptions formOptions() {
        return service.formOptions();
    }

    @GetMapping("/{id}")
    @RequirePermission(area = Area.TREES_FELLING, action = Action.READ)
    @Operation(summary = "Get one lot")
    public SiteLotView get(@PathVariable Long id) {
        return service.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @RequirePermission(area = Area.TREES_FELLING, action = Action.CREATE)
    @Operation(summary = "Register a lot", description = "A new site name creates the site. A permit number adds the lot to that permit.")
    public SiteLotView create(@Validated @RequestBody SiteLotInput input) {
        return service.create(input);
    }

    @PutMapping("/{id}")
    @RequirePermission(area = Area.TREES_FELLING, action = Action.UPDATE)
    @Operation(summary = "Edit a lot", description = "Send the version you loaded (409 VERSION_CONFLICT if someone saved first).")
    public SiteLotView update(@PathVariable Long id, @Validated @RequestBody SiteLotInput input) {
        return service.update(id, input);
    }

    @PostMapping("/{id}/close")
    @RequirePermission(area = Area.TREES_FELLING, action = Action.APPROVE)
    @Operation(summary = "Close a lot when work on it is finished", description = "Reason of at least 10 characters.")
    public SiteLotView close(@PathVariable Long id, @Validated @RequestBody CloseLotRequest body) {
        return service.close(id, body);
    }
}
