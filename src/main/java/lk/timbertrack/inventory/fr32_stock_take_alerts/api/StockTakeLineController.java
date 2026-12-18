package lk.timbertrack.inventory.fr32_stock_take_alerts.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import lk.timbertrack.core.web.ApiPaths;
import lk.timbertrack.core.security.Action;
import lk.timbertrack.core.security.Area;
import lk.timbertrack.core.security.RequirePermission;
import lk.timbertrack.inventory.fr32_stock_take_alerts.api.dto.ReconcileLineRequest;
import lk.timbertrack.inventory.fr32_stock_take_alerts.api.dto.RejectLineRequest;
import lk.timbertrack.inventory.fr32_stock_take_alerts.api.dto.StockTakeLineResponse;
import lk.timbertrack.inventory.fr32_stock_take_alerts.api.dto.StockTakeSessionOption;
import lk.timbertrack.inventory.fr32_stock_take_alerts.service.StockTakeLineService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** FR-32 stock take page: sessions for the picker, counted lines, and the per-line reconcile decision. */
@RestController
@RequestMapping(ApiPaths.V1 + "/inventory/stock-take")
@Tag(name = "FR-32 Stock take and alerts")
public class StockTakeLineController {

    private final StockTakeLineService service;

    public StockTakeLineController(StockTakeLineService service) {
        this.service = service;
    }

    @GetMapping("/sessions")
    @RequirePermission(area = Area.INVENTORY, action = Action.READ)
    @Operation(summary = "Stock take sessions for the picker, newest first")
    public List<StockTakeSessionOption> sessions() {
        return service.sessions();
    }

    @GetMapping("/lines")
    @RequirePermission(area = Area.INVENTORY, action = Action.READ)
    @Operation(summary = "Counted lines of one session (default: the newest session)")
    public List<StockTakeLineResponse> lines(@RequestParam(required = false) Long sessionId) {
        return service.lines(sessionId);
    }

    @PostMapping("/lines/{id}/approve")
    @RequirePermission(area = Area.INVENTORY, action = Action.APPROVE)
    @Operation(summary = "Reconcile one line: book its variance as a stock adjustment (BR-07, BR-09)")
    public StockTakeLineResponse approve(@PathVariable long id, @Valid @RequestBody ReconcileLineRequest body) {
        return service.approve(id, body);
    }

    @PostMapping("/lines/{id}/reject")
    @RequirePermission(area = Area.INVENTORY, action = Action.APPROVE)
    @Operation(summary = "Send one line back for a recount, with a reason")
    public StockTakeLineResponse reject(@PathVariable long id, @Valid @RequestBody RejectLineRequest body) {
        return service.reject(id, body);
    }
}
