package lk.timbertrack.inventory.fr30_stock_by_location.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lk.timbertrack.core.web.ApiPaths;
import lk.timbertrack.inventory.fr30_stock_by_location.service.StockByLocationExtrasService;
import java.util.List;
import lk.timbertrack.core.security.Action;
import lk.timbertrack.core.security.Area;
import lk.timbertrack.core.security.RequirePermission;
import lk.timbertrack.inventory.fr30_stock_by_location.api.dto.LocationStockView;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** FR-30 Stock by location. */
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
    @Operation(summary = "Stock per location, with child locations rolled up")
    public List<LocationStockView> stockByLocation() {
        return service.stockByLocation();
    }
}
