package lk.timbertrack.inventory.fr29_stock_overview.api;

import com.fasterxml.jackson.databind.JsonNode;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.Map;
import lk.timbertrack.core.security.Action;
import lk.timbertrack.core.security.Area;
import lk.timbertrack.core.security.RequirePermission;
import lk.timbertrack.core.web.ApiPaths;
import lk.timbertrack.inventory.fr29_stock_overview.service.StockOverviewExtrasService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** FR-29 Stock overview: report, search, print and workflow endpoints (see StockOverviewExtrasService). */
@RestController
@RequestMapping(ApiPaths.V1)
@Tag(name = "FR-29 Stock overview")
public class StockOverviewExtrasController {

    private final StockOverviewExtrasService service;

    public StockOverviewExtrasController(StockOverviewExtrasService service) {
        this.service = service;
    }

    @GetMapping("/inventory/stock-overview/summary")
    @RequirePermission(area = Area.INVENTORY, action = Action.READ)
    @Operation(summary = "Totals by species, grade and status for the overview cards", description = "Not built yet: returns 501 NOT_IMPLEMENTED until FR-29 is done.")
    public JsonNode summary(@RequestParam Map<String, String> params) {
        return service.summary(params);
    }
}
