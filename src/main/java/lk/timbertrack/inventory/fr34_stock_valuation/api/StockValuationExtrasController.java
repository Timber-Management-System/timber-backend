package lk.timbertrack.inventory.fr34_stock_valuation.api;

import com.fasterxml.jackson.databind.JsonNode;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lk.timbertrack.core.security.Action;
import lk.timbertrack.core.security.Area;
import lk.timbertrack.core.security.RequirePermission;
import lk.timbertrack.core.web.ApiPaths;
import lk.timbertrack.inventory.fr34_stock_valuation.service.StockValuationExtrasService;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** FR-34 Stock valuation: report, search, print and workflow endpoints (see StockValuationExtrasService). */
@RestController
@RequestMapping(ApiPaths.V1)
@Tag(name = "FR-34 Stock valuation")
public class StockValuationExtrasController {

    private final StockValuationExtrasService service;

    public StockValuationExtrasController(StockValuationExtrasService service) {
        this.service = service;
    }

    @PostMapping("/inventory/stock-valuation/snapshots")
    @RequirePermission(area = Area.INVENTORY, action = Action.UPDATE)
    @Operation(summary = "Store today's valuation (one row per stock item, unit_cost x on_hand_m3)", description = "Not built yet: returns 501 NOT_IMPLEMENTED until FR-34 is done.")
    public JsonNode takeSnapshot(@RequestBody(required = false) JsonNode body) {
        return service.takeSnapshot(body);
    }
}
