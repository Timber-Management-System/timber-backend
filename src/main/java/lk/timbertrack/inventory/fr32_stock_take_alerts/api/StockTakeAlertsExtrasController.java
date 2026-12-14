package lk.timbertrack.inventory.fr32_stock_take_alerts.api;

import com.fasterxml.jackson.databind.JsonNode;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.Map;
import lk.timbertrack.core.security.Action;
import lk.timbertrack.core.security.Area;
import lk.timbertrack.core.security.RequirePermission;
import lk.timbertrack.core.web.ApiPaths;
import lk.timbertrack.inventory.fr32_stock_take_alerts.service.StockTakeAlertsExtrasService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** FR-32 Stock take and alerts: report, search, print and workflow endpoints (see StockTakeAlertsExtrasService). */
@RestController
@RequestMapping(ApiPaths.V1)
@Tag(name = "FR-32 Stock take and alerts")
public class StockTakeAlertsExtrasController {

    private final StockTakeAlertsExtrasService service;

    public StockTakeAlertsExtrasController(StockTakeAlertsExtrasService service) {
        this.service = service;
    }

    @GetMapping("/inventory/stock-take/alerts")
    @RequirePermission(area = Area.INVENTORY, action = Action.READ)
    @Operation(summary = "Items below min_threshold_m3 and counts with a variance", description = "Not built yet: returns 501 NOT_IMPLEMENTED until FR-32 is done.")
    public JsonNode alerts(@RequestParam Map<String, String> params) {
        return service.alerts(params);
    }
}
