package lk.timbertrack.inventory.fr31_stock_movements.api;

import com.fasterxml.jackson.databind.JsonNode;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lk.timbertrack.core.security.Action;
import lk.timbertrack.core.security.Area;
import lk.timbertrack.core.security.RequirePermission;
import lk.timbertrack.core.web.ApiPaths;
import lk.timbertrack.inventory.fr31_stock_movements.service.StockMovementsExtrasService;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** FR-31 Stock movements and adjustments: report, search, print and workflow endpoints (see StockMovementsExtrasService). */
@RestController
@RequestMapping(ApiPaths.V1)
@Tag(name = "FR-31 Stock movements and adjustments")
public class StockMovementsExtrasController {

    private final StockMovementsExtrasService service;

    public StockMovementsExtrasController(StockMovementsExtrasService service) {
        this.service = service;
    }

    @PostMapping("/inventory/stock-movements/transfer")
    @RequirePermission(area = Area.INVENTORY, action = Action.CREATE)
    @Operation(summary = "Move stock between locations: one OUT and one IN movement in one transaction", description = "Not built yet: returns 501 NOT_IMPLEMENTED until FR-31 is done.")
    public JsonNode transfer(@RequestBody(required = false) JsonNode body) {
        return service.transfer(body);
    }
}
