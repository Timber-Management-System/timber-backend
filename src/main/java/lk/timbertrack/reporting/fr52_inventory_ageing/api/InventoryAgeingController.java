package lk.timbertrack.reporting.fr52_inventory_ageing.api;

import com.fasterxml.jackson.databind.JsonNode;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.Map;
import lk.timbertrack.core.security.Action;
import lk.timbertrack.core.security.Area;
import lk.timbertrack.core.security.RequirePermission;
import lk.timbertrack.core.web.ApiPaths;
import lk.timbertrack.reporting.fr52_inventory_ageing.service.InventoryAgeingService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** FR-52 Inventory ageing report: report, search, print and workflow endpoints (see InventoryAgeingService). */
@RestController
@RequestMapping(ApiPaths.V1)
@Tag(name = "FR-52 Inventory ageing report")
public class InventoryAgeingController {

    private final InventoryAgeingService service;

    public InventoryAgeingController(InventoryAgeingService service) {
        this.service = service;
    }

    @GetMapping("/reports/inventory-ageing")
    @RequirePermission(area = Area.REPORTS, action = Action.READ)
    @Operation(summary = "Stock by age bucket (0-30, 31-60, 61-90, 90+ days) and status", description = "Not built yet: returns 501 NOT_IMPLEMENTED until FR-52 is done.")
    public JsonNode report(@RequestParam Map<String, String> params) {
        return service.report(params);
    }
}
