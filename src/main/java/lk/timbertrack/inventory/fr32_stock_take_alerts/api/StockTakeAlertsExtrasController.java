package lk.timbertrack.inventory.fr32_stock_take_alerts.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.Map;
import lk.timbertrack.core.security.Action;
import lk.timbertrack.core.security.Area;
import lk.timbertrack.core.security.RequirePermission;
import lk.timbertrack.core.web.ApiPaths;
import lk.timbertrack.inventory.fr32_stock_take_alerts.api.dto.StockTakeAlertsResponse;
import lk.timbertrack.inventory.fr32_stock_take_alerts.api.dto.StockThresholdRequest;
import lk.timbertrack.inventory.fr32_stock_take_alerts.service.StockTakeAlertsExtrasService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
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
    @Operation(summary = "Items below min_threshold_m3 and counts with a variance")
    public StockTakeAlertsResponse alerts(@RequestParam Map<String, String> params) {
        return service.alerts(params);
    }

    @PutMapping("/inventory/stock-take/thresholds/{itemId}")
    @RequirePermission(area = Area.INVENTORY, action = Action.UPDATE)
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Set the minimum stock level of an item")
    public void setThreshold(@PathVariable long itemId, @Valid @RequestBody StockThresholdRequest body) {
        service.setThreshold(itemId, body.minThresholdM3());
    }
}
