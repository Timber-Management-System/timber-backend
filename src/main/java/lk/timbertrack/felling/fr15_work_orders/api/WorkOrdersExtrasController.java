package lk.timbertrack.felling.fr15_work_orders.api;

import com.fasterxml.jackson.databind.JsonNode;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.Map;
import lk.timbertrack.core.security.Action;
import lk.timbertrack.core.security.Area;
import lk.timbertrack.core.security.RequirePermission;
import lk.timbertrack.core.web.ApiPaths;
import lk.timbertrack.felling.fr15_work_orders.service.WorkOrdersExtrasService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** FR-15 Work orders: report, search, print and workflow endpoints (see WorkOrdersExtrasService). */
@RestController
@RequestMapping(ApiPaths.V1)
@Tag(name = "FR-15 Work orders")
public class WorkOrdersExtrasController {

    private final WorkOrdersExtrasService service;

    public WorkOrdersExtrasController(WorkOrdersExtrasService service) {
        this.service = service;
    }

    @GetMapping("/felling/coordinators")
    @RequirePermission(area = Area.TREES_FELLING, action = Action.READ)
    @Operation(summary = "Users who can lead a felling team (for the team leader dropdown)", description = "Not built yet: returns 501 NOT_IMPLEMENTED until FR-15 is done.")
    public JsonNode coordinators(@RequestParam Map<String, String> params) {
        return service.coordinators(params);
    }
}
