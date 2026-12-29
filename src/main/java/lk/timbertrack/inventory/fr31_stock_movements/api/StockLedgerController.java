package lk.timbertrack.inventory.fr31_stock_movements.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import lk.timbertrack.core.security.Action;
import lk.timbertrack.core.security.Area;
import lk.timbertrack.core.security.RequirePermission;
import lk.timbertrack.core.web.ApiPaths;
import lk.timbertrack.inventory.fr31_stock_movements.api.dto.LedgerEntryView;
import lk.timbertrack.inventory.fr31_stock_movements.api.dto.RecordMovementInput;
import lk.timbertrack.inventory.fr31_stock_movements.service.StockLedgerService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(ApiPaths.V1 + "/inventory/stock-ledger")
@Tag(name = "FR-31 Stock movements and adjustments")
public class StockLedgerController {

    private final StockLedgerService service;

    public StockLedgerController(StockLedgerService service) {
        this.service = service;
    }

    @GetMapping
    @RequirePermission(area = Area.INVENTORY, action = Action.READ)
    @Operation(summary = "Movements with item, location and user names, including adjustments awaiting approval")
    public List<LedgerEntryView> entries() {
        return service.entries();
    }

    @PostMapping
    @RequirePermission(area = Area.INVENTORY, action = Action.CREATE)
    @Operation(summary = "Record a movement", description = "RECEIVE and ISSUE post at once, ADJUST and SCRAP wait for approval.")
    public LedgerEntryView record(@Valid @RequestBody RecordMovementInput body) {
        return service.record(body);
    }
}
