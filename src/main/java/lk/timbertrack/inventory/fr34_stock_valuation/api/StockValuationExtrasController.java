package lk.timbertrack.inventory.fr34_stock_valuation.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import lk.timbertrack.core.security.Action;
import lk.timbertrack.core.security.Area;
import lk.timbertrack.core.security.RequirePermission;
import lk.timbertrack.core.web.ApiPaths;
import lk.timbertrack.inventory.fr34_stock_valuation.api.dto.SnapshotView;
import lk.timbertrack.inventory.fr34_stock_valuation.service.StockValuationExtrasService;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** FR-34 Stock valuation. */
@RestController
@RequestMapping(ApiPaths.V1)
@Tag(name = "FR-34 Stock valuation")
public class StockValuationExtrasController {

    private final StockValuationExtrasService service;

    public StockValuationExtrasController(
            StockValuationExtrasService service) {
        this.service = service;
    }

    @PostMapping("/inventory/stock-valuation/snapshots")
    @RequirePermission(
            area = Area.INVENTORY,
            action = Action.UPDATE
    )
    @Operation(
            summary = "Create today's stock valuation snapshots",
            description = "Creates or refreshes one valuation snapshot per stock item for today."
    )
    public SnapshotView takeSnapshot() {
        return service.takeSnapshot();
    }
}
