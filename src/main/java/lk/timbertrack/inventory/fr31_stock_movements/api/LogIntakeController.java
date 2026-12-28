package lk.timbertrack.inventory.fr31_stock_movements.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lk.timbertrack.core.security.Action;
import lk.timbertrack.core.security.Area;
import lk.timbertrack.core.security.RequirePermission;
import lk.timbertrack.core.web.ApiPaths;
import lk.timbertrack.inventory.fr31_stock_movements.api.dto.LogIntakeResponse;
import lk.timbertrack.inventory.fr31_stock_movements.service.LogIntakeService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(ApiPaths.V1 + "/inventory/log-intake")
@Tag(name = "FR-31 Log intake")
public class LogIntakeController {

    private final LogIntakeService service;

    public LogIntakeController(LogIntakeService service) {
        this.service = service;
    }

    @GetMapping("/{receiptId}")
    @RequirePermission(area = Area.INVENTORY, action = Action.READ)
    @Operation(summary = "How many logs of a confirmed receipt are in yard stock")
    public LogIntakeResponse status(@PathVariable Long receiptId) {
        return service.status(receiptId);
    }

    @PostMapping("/{receiptId}")
    @RequirePermission(area = Area.INVENTORY, action = Action.CREATE)
    @Operation(summary = "Add the logs of a confirmed receipt to yard stock (safe to repeat)")
    public LogIntakeResponse post(@PathVariable Long receiptId) {
        return service.post(receiptId);
    }
}
