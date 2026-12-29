package lk.timbertrack.finance.fr49_profitability.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lk.timbertrack.core.web.ApiPaths;
import lk.timbertrack.finance.fr49_profitability.api.dto.ProfitabilityData;
import lk.timbertrack.finance.fr49_profitability.service.ProfitAccess;
import lk.timbertrack.finance.fr49_profitability.service.ProfitabilityService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** FR-49 profitability (S-10.4). The margin target and floor are kept with /finance/profitability/margin-settings. */
@RestController
@RequestMapping(ApiPaths.V1 + "/finance/profitability")
@Tag(name = "FR-49 Profitability")
public class ProfitabilityController {

    private final ProfitabilityService service;

    public ProfitabilityController(ProfitabilityService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "Profit lines of the last two years, cost rates and margin settings",
            description = "Needs INVOICES_PAYMENTS:CREATE or APPROVE, CUSTOMERS_SALES:APPROVE, or the Auditor role.")
    public ProfitabilityData data() {
        ProfitAccess.requireReader();
        return service.data();
    }
}
