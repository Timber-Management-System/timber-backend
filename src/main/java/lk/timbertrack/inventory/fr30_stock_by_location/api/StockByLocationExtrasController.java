package lk.timbertrack.inventory.fr30_stock_by_location.api;

import com.fasterxml.jackson.databind.JsonNode;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.Map;
import lk.timbertrack.core.security.Action;
import lk.timbertrack.core.security.Area;
import lk.timbertrack.core.security.RequirePermission;
import lk.timbertrack.core.web.ApiPaths;
import lk.timbertrack.inventory.fr30_stock_by_location.service.StockByLocationExtrasService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** FR-30 Stock by location: report, search, print and workflow endpoints (see StockByLocationExtrasService). */
@RestController
@RequestMapping(ApiPaths.V1)
@Tag(name = "FR-30 Stock by location")
public class StockByLocationExtrasController {

    private final StockByLocationExtrasService service;

    public StockByLocationExtrasController(StockByLocationExtrasService service) {
        this.service = service;
    }

    @GetMapping("/inventory/stock-by-location")
    @RequirePermission(area = Area.INVENTORY, action = Action.READ)
    @Operation(summary = "Stock grouped by location (and child locations), with m3 and value", description = "Not built yet: returns 501 NOT_IMPLEMENTED until FR-30 is done.")
    public JsonNode stockByLocation(@RequestParam Map<String, String> params) {
        return service.stockByLocation(params);
    }
}
