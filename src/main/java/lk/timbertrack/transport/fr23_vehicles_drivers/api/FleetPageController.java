package lk.timbertrack.transport.fr23_vehicles_drivers.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lk.timbertrack.core.security.Action;
import lk.timbertrack.core.security.Area;
import lk.timbertrack.core.security.RequirePermission;
import lk.timbertrack.core.web.ApiPaths;
import lk.timbertrack.transport.fr23_vehicles_drivers.api.dto.FleetInput;
import lk.timbertrack.transport.fr23_vehicles_drivers.api.dto.FleetState;
import lk.timbertrack.transport.fr23_vehicles_drivers.service.FleetPageService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** FR-23: the endpoints of the vehicles and drivers page. Plain record endpoints are under /records. */
@RestController
@RequestMapping(ApiPaths.V1 + "/transport/vehicles-drivers")
@Tag(name = "FR-23 Vehicles and drivers")
public class FleetPageController {

    private final FleetPageService service;

    public FleetPageController(FleetPageService service) {
        this.service = service;
    }

    @GetMapping
    @RequirePermission(area = Area.TRANSPORT, action = Action.READ)
    @Operation(summary = "Vehicles, drivers, fuel and maintenance logs for the page")
    public FleetState state() {
        return service.state();
    }

    @PostMapping("/vehicles")
    @RequirePermission(area = Area.TRANSPORT, action = Action.CREATE)
    @Operation(summary = "Add a vehicle")
    public FleetState createVehicle(@Valid @RequestBody FleetInput.Vehicle input) {
        return service.saveVehicle(null, input);
    }

    @PutMapping("/vehicles/{id}")
    @RequirePermission(area = Area.TRANSPORT, action = Action.UPDATE)
    @Operation(summary = "Change a vehicle")
    public FleetState updateVehicle(@PathVariable Long id, @Valid @RequestBody FleetInput.Vehicle input) {
        return service.saveVehicle(id, input);
    }

    @PostMapping("/drivers")
    @RequirePermission(area = Area.TRANSPORT, action = Action.CREATE)
    @Operation(summary = "Add a driver")
    public FleetState createDriver(@Valid @RequestBody FleetInput.Driver input) {
        return service.saveDriver(null, input);
    }

    @PutMapping("/drivers/{id}")
    @RequirePermission(area = Area.TRANSPORT, action = Action.UPDATE)
    @Operation(summary = "Change a driver")
    public FleetState updateDriver(@PathVariable Long id, @Valid @RequestBody FleetInput.Driver input) {
        return service.saveDriver(id, input);
    }

    @PostMapping("/fuel-logs")
    @RequirePermission(area = Area.TRANSPORT, action = Action.CREATE)
    @Operation(summary = "Record a fuel fill")
    public FleetState logFuel(@Valid @RequestBody FleetInput.Fuel input) {
        return service.logFuel(input);
    }

    @PostMapping("/maintenance-logs")
    @RequirePermission(area = Area.TRANSPORT, action = Action.CREATE)
    @Operation(summary = "Record a service or repair")
    public FleetState logMaintenance(@Valid @RequestBody FleetInput.Maintenance input) {
        return service.logMaintenance(input);
    }

    @PostMapping("/renew")
    @RequirePermission(area = Area.TRANSPORT, action = Action.UPDATE)
    @Operation(summary = "Renew a vehicle licence or a driver licence for one year")
    public FleetState renew(@Valid @RequestBody FleetInput.Renew input) {
        return service.renew(input);
    }
}
