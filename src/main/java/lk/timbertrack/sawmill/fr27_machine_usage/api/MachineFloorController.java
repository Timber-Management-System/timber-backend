package lk.timbertrack.sawmill.fr27_machine_usage.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lk.timbertrack.core.security.Action;
import lk.timbertrack.core.security.Area;
import lk.timbertrack.core.security.RequirePermission;
import lk.timbertrack.core.web.ApiPaths;
import lk.timbertrack.sawmill.fr27_machine_usage.api.dto.MachineFloor;
import lk.timbertrack.sawmill.fr27_machine_usage.service.MachineFloorService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(ApiPaths.V1 + "/sawmill/machine-usage/floor")
@Tag(name = "FR-27 Machine usage")
public class MachineFloorController {

    private final MachineFloorService service;

    public MachineFloorController(MachineFloorService service) {
        this.service = service;
    }

    @GetMapping
    @RequirePermission(area = Area.PRODUCTION, action = Action.READ)
    @Operation(summary = "Machines, sessions, downtime and the choices for a new session")
    public MachineFloor.View view() {
        return service.view();
    }

    @PostMapping("/machines")
    @RequirePermission(area = Area.PRODUCTION, action = Action.CREATE)
    @Operation(summary = "Add a machine")
    public MachineFloor.View addMachine(@RequestBody MachineFloor.NewMachine in) {
        return service.addMachine(in);
    }

    @PostMapping("/sessions")
    @RequirePermission(area = Area.PRODUCTION, action = Action.CREATE)
    @Operation(summary = "Start a machine")
    public MachineFloor.View start(@RequestBody MachineFloor.NewSession in) {
        return service.start(in);
    }

    @PostMapping("/sessions/{id}/stop")
    @RequirePermission(area = Area.PRODUCTION, action = Action.UPDATE)
    @Operation(summary = "Stop a running machine")
    public MachineFloor.View stop(@PathVariable Long id) {
        return service.stop(id);
    }

    @PostMapping("/downtime")
    @RequirePermission(area = Area.PRODUCTION, action = Action.CREATE)
    @Operation(summary = "Log machine downtime")
    public MachineFloor.View addDowntime(@RequestBody MachineFloor.NewDowntime in) {
        return service.addDowntime(in);
    }
}
