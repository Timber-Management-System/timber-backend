package lk.timbertrack.finance.fr46_costing.api;

import com.fasterxml.jackson.databind.JsonNode;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.Map;
import lk.timbertrack.core.security.Action;
import lk.timbertrack.core.security.Area;
import lk.timbertrack.core.security.RequirePermission;
import lk.timbertrack.core.web.ApiPaths;
import lk.timbertrack.finance.fr46_costing.service.CostingExtrasService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** FR-46 Costing: report, search, print and workflow endpoints (see CostingExtrasService). */
@RestController
@RequestMapping(ApiPaths.V1)
@Tag(name = "FR-46 Costing")
public class CostingExtrasController {

    private final CostingExtrasService service;

    public CostingExtrasController(CostingExtrasService service) {
        this.service = service;
    }

    @GetMapping("/finance/costing")
    @RequirePermission(area = Area.INVOICES_PAYMENTS, action = Action.READ)
    @Operation(summary = "Cost per processing order / batch: logs, labour, machine, transport, overhead", description = "Not built yet: returns 501 NOT_IMPLEMENTED until FR-46 is done.")
    public JsonNode costPerBatch(@RequestParam Map<String, String> params) {
        return service.costPerBatch(params);
    }
}
