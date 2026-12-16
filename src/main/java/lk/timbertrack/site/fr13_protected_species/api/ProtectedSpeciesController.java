package lk.timbertrack.site.fr13_protected_species.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lk.timbertrack.core.security.Action;
import lk.timbertrack.core.security.Area;
import lk.timbertrack.core.security.RequirePermission;
import lk.timbertrack.core.web.ApiPaths;
import lk.timbertrack.core.web.PageQuery;
import lk.timbertrack.core.web.PageResponse;
import lk.timbertrack.site.fr13_protected_species.api.dto.ProtectedSpeciesInput;
import lk.timbertrack.site.fr13_protected_species.api.dto.ProtectedSpeciesView;
import lk.timbertrack.site.fr13_protected_species.service.ProtectedSpeciesService;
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
 * FR-13 protected species (screen S-03.5). The list is legal data, so changing it needs TREES_FELLING approve
 * (supervisors and managers, not field teams). No delete (BR-09): a species is DELISTED.
 */
@RestController
@RequestMapping(ApiPaths.V1 + "/site-tree/protected-species")
@Tag(name = "FR-13 Protected species")
public class ProtectedSpeciesController {

    private final ProtectedSpeciesService service;

    public ProtectedSpeciesController(ProtectedSpeciesService service) {
        this.service = service;
    }

    @GetMapping
    @RequirePermission(area = Area.TREES_FELLING, action = Action.READ)
    @Operation(summary = "The protected species list", description = "A to Z. q = name, code, scientific name or reference. Filter: status.")
    public PageResponse<ProtectedSpeciesView> list(@ParameterObject PageQuery page, @RequestParam(required = false) String status) {
        return service.list(page, status);
    }

    @GetMapping("/{id}")
    @RequirePermission(area = Area.TREES_FELLING, action = Action.READ)
    @Operation(summary = "One species with its history")
    public ProtectedSpeciesView get(@PathVariable Long id) {
        return service.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @RequirePermission(area = Area.TREES_FELLING, action = Action.APPROVE)
    @Operation(summary = "Add a species to the list", description = "The species must be in master data (422 UNKNOWN_SPECIES); 409 DUPLICATE.")
    public ProtectedSpeciesView create(@Validated @RequestBody ProtectedSpeciesInput input) {
        return service.create(input);
    }

    @PutMapping("/{id}")
    @RequirePermission(area = Area.TREES_FELLING, action = Action.APPROVE)
    @Operation(summary = "Change a species on the list", description = "reason of 10+ characters. Becoming PROTECTED flags its pending and "
            + "approved trees; leaving PROTECTED sends its protected trees back for approval.")
    public ProtectedSpeciesView update(@PathVariable Long id, @Validated @RequestBody ProtectedSpeciesInput input) {
        return service.update(id, input);
    }
}
