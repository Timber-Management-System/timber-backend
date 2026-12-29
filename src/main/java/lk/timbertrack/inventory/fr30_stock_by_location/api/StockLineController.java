package lk.timbertrack.inventory.fr30_stock_by_location.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import lk.timbertrack.core.security.Action;
import lk.timbertrack.core.security.Area;
import lk.timbertrack.core.security.RequirePermission;
import lk.timbertrack.core.web.ApiPaths;
import lk.timbertrack.inventory.fr30_stock_by_location.api.dto.StockLineInput;
import lk.timbertrack.inventory.fr30_stock_by_location.api.dto.StockLineView;
import lk.timbertrack.inventory.fr30_stock_by_location.service.StockLineService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(ApiPaths.V1 + "/inventory/stock-lines")
@Tag(name = "FR-30 Stock by location")
public class StockLineController {

    private final StockLineService service;

    public StockLineController(StockLineService service) {
        this.service = service;
    }

    @GetMapping
    @RequirePermission(area = Area.INVENTORY, action = Action.READ)
    @Operation(summary = "Every stock item with species, location and open reservations")
    public List<StockLineView> lines() {
        return service.lines();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @RequirePermission(area = Area.INVENTORY, action = Action.CREATE)
    @Operation(summary = "Add stock as a new line")
    public StockLineView create(@Valid @RequestBody StockLineInput body) {
        return service.create(body);
    }

    @PutMapping("/{id}")
    @RequirePermission(area = Area.INVENTORY, action = Action.UPDATE)
    @Operation(summary = "Change a line or move it to the next stage")
    public StockLineView update(@PathVariable Long id, @Valid @RequestBody StockLineInput body) {
        return service.update(id, body);
    }
}
