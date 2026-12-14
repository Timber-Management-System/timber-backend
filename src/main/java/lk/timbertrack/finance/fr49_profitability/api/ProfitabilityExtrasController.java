package lk.timbertrack.finance.fr49_profitability.api;

import com.fasterxml.jackson.databind.JsonNode;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.Map;
import lk.timbertrack.core.security.Action;
import lk.timbertrack.core.security.Area;
import lk.timbertrack.core.security.RequirePermission;
import lk.timbertrack.core.web.ApiPaths;
import lk.timbertrack.finance.fr49_profitability.service.ProfitabilityExtrasService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** FR-49 Profitability: report, search, print and workflow endpoints (see ProfitabilityExtrasService). */
@RestController
@RequestMapping(ApiPaths.V1)
@Tag(name = "FR-49 Profitability")
public class ProfitabilityExtrasController {

    private final ProfitabilityExtrasService service;

    public ProfitabilityExtrasController(ProfitabilityExtrasService service) {
        this.service = service;
    }

    @GetMapping("/finance/profitability")
    @RequirePermission(area = Area.INVOICES_PAYMENTS, action = Action.READ)
    @Operation(summary = "Revenue, cost and margin % by customer, species, product and period; flag rows under warning_margin_pct", description = "Not built yet: returns 501 NOT_IMPLEMENTED until FR-49 is done.")
    public JsonNode profitability(@RequestParam Map<String, String> params) {
        return service.profitability(params);
    }
}
