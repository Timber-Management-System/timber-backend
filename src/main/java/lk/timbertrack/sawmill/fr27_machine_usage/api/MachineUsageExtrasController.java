package lk.timbertrack.sawmill.fr27_machine_usage.api;

import com.fasterxml.jackson.databind.JsonNode;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.Map;
import lk.timbertrack.core.security.Action;
import lk.timbertrack.core.security.Area;
import lk.timbertrack.core.security.RequirePermission;
import lk.timbertrack.core.web.ApiPaths;
import lk.timbertrack.sawmill.fr27_machine_usage.service.MachineUsageExtrasService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** FR-27 Machine usage: report, search, print and workflow endpoints (see MachineUsageExtrasService). */
@RestController
@RequestMapping(ApiPaths.V1)
@Tag(name = "FR-27 Machine usage")
public class MachineUsageExtrasController {

    private final MachineUsageExtrasService service;

    public MachineUsageExtrasController(MachineUsageExtrasService service) {
        this.service = service;
    }

    @GetMapping("/sawmill/machine-usage/utilisation")
    @RequirePermission(area = Area.PRODUCTION, action = Action.READ)
    @Operation(summary = "Run hours, downtime and utilisation % per machine for a date range", description = "Not built yet: returns 501 NOT_IMPLEMENTED until FR-27 is done.")
    public JsonNode utilisation(@RequestParam Map<String, String> params) {
        return service.utilisation(params);
    }
}
