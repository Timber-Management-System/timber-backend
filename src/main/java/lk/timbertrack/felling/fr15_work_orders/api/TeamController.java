package lk.timbertrack.felling.fr15_work_orders.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import lk.timbertrack.core.security.Action;
import lk.timbertrack.core.security.Area;
import lk.timbertrack.core.security.RequirePermission;
import lk.timbertrack.core.web.ApiPaths;
import lk.timbertrack.felling.fr15_work_orders.api.dto.TeamInput;
import lk.timbertrack.felling.fr15_work_orders.api.dto.TeamView;
import lk.timbertrack.felling.fr15_work_orders.service.TeamService;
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

/** FR-15 felling teams and the people who can coordinate felling. Teams are made inactive, never deleted. */
@RestController
@RequestMapping(ApiPaths.V1 + "/felling")
@Tag(name = "FR-15 Work orders")
public class TeamController {

    private final TeamService service;

    public TeamController(TeamService service) {
        this.service = service;
    }

    @GetMapping("/teams")
    @RequirePermission(area = Area.TREES_FELLING, action = Action.READ)
    @Operation(summary = "Felling teams", description = "Active teams by code; includeInactive=true for all.")
    public List<TeamView> list(@RequestParam(defaultValue = "false") boolean includeInactive) {
        return service.list(includeInactive);
    }

    @GetMapping("/teams/{id}")
    @RequirePermission(area = Area.TREES_FELLING, action = Action.READ)
    @Operation(summary = "One team (by code or id)")
    public TeamView get(@PathVariable String id) {
        return service.get(id);
    }

    @PostMapping("/teams")
    @ResponseStatus(HttpStatus.CREATED)
    @RequirePermission(area = Area.TREES_FELLING, action = Action.APPROVE)
    @Operation(summary = "Add a team", description = "409 DUPLICATE_TEAM; 422 UNKNOWN_COORDINATOR for the leader.")
    public TeamView create(@Validated @RequestBody TeamInput input) {
        return service.create(input);
    }

    @PutMapping("/teams/{id}")
    @RequirePermission(area = Area.TREES_FELLING, action = Action.APPROVE)
    @Operation(summary = "Change a team or make it inactive", description = "409 TEAM_IN_USE while it has open work orders.")
    public TeamView update(@PathVariable String id, @Validated @RequestBody TeamInput input) {
        return service.update(id, input);
    }

    @GetMapping("/coordinators")
    @RequirePermission(area = Area.TREES_FELLING, action = Action.READ)
    @Operation(summary = "People who can coordinate felling or lead a team (names)")
    public List<String> coordinators() {
        return service.coordinators();
    }
}
