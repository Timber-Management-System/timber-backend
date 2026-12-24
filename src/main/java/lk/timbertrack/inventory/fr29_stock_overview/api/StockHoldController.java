package lk.timbertrack.inventory.fr29_stock_overview.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lk.timbertrack.core.security.Action;
import lk.timbertrack.core.security.Area;
import lk.timbertrack.core.security.RequirePermission;
import lk.timbertrack.core.web.ApiPaths;
import lk.timbertrack.inventory.fr29_stock_overview.api.dto.ReleaseInput;
import lk.timbertrack.inventory.fr29_stock_overview.api.dto.ReserveInput;
import lk.timbertrack.inventory.fr29_stock_overview.service.StockHoldService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(ApiPaths.V1 + "/inventory/stock-holds")
@Tag(name = "FR-29 Stock overview")
public class StockHoldController {

    private final StockHoldService service;

    public StockHoldController(StockHoldService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @RequirePermission(area = Area.INVENTORY, action = Action.UPDATE)
    @Operation(summary = "Reserve timber")
    public void reserve(@Valid @RequestBody ReserveInput body) {
        service.reserve(body);
    }

    @PostMapping("/{id}/release")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @RequirePermission(area = Area.INVENTORY, action = Action.UPDATE)
    @Operation(summary = "Release some or all of a reservation")
    public void release(@PathVariable Long id, @Valid @RequestBody ReleaseInput body) {
        service.release(id, body);
    }
}
