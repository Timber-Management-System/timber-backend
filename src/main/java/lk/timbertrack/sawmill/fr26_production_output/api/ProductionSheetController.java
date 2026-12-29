package lk.timbertrack.sawmill.fr26_production_output.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import lk.timbertrack.core.security.Action;
import lk.timbertrack.core.security.Area;
import lk.timbertrack.core.security.RequirePermission;
import lk.timbertrack.core.web.ApiPaths;
import lk.timbertrack.sawmill.fr26_production_output.api.dto.ProductionSheet;
import lk.timbertrack.sawmill.fr26_production_output.service.ProductionSheetService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(ApiPaths.V1 + "/sawmill/production-output/orders")
@Tag(name = "FR-26 Production output")
public class ProductionSheetController {

    private final ProductionSheetService service;

    public ProductionSheetController(ProductionSheetService service) {
        this.service = service;
    }

    @GetMapping
    @RequirePermission(area = Area.PRODUCTION, action = Action.READ)
    @Operation(summary = "Processing orders with logs, for recording output")
    public List<ProductionSheet.Order> orders() {
        return service.orders();
    }

    @GetMapping("/{orderId}")
    @RequirePermission(area = Area.PRODUCTION, action = Action.READ)
    @Operation(summary = "Output sheet of one processing order")
    public ProductionSheet.View sheet(@PathVariable Long orderId) {
        return service.sheet(orderId);
    }

    @PutMapping("/{orderId}")
    @RequirePermission(area = Area.PRODUCTION, action = Action.UPDATE)
    @Operation(summary = "Save the output sheet as a draft")
    public ProductionSheet.View saveDraft(@PathVariable Long orderId, @RequestBody ProductionSheet.Input input) {
        return service.saveDraft(orderId, input);
    }

    @PostMapping("/{orderId}/post")
    @RequirePermission(area = Area.PRODUCTION, action = Action.UPDATE)
    @Operation(summary = "Save the output: check BR-14, add the sawn timber to stock and queue it for inspection")
    public ProductionSheet.View post(@PathVariable Long orderId, @RequestBody ProductionSheet.Input input) {
        return service.post(orderId, input);
    }

    @PostMapping("/{orderId}/reopen")
    @RequirePermission(area = Area.PRODUCTION, action = Action.UPDATE)
    @Operation(summary = "Re-open a saved output with a reason and take its timber out of stock")
    public ProductionSheet.View reopen(@PathVariable Long orderId, @RequestBody ProductionSheet.Reopen body) {
        return service.reopen(orderId, body);
    }
}
