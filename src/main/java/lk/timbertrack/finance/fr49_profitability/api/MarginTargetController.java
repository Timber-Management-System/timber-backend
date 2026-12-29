package lk.timbertrack.finance.fr49_profitability.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lk.timbertrack.finance.fr49_profitability.api.dto.MarginTargets;
import lk.timbertrack.finance.fr49_profitability.service.MarginTargetService;
import lk.timbertrack.core.security.Action;
import lk.timbertrack.core.security.Area;
import lk.timbertrack.core.security.RequirePermission;
import lk.timbertrack.core.web.ApiPaths;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** FR-49 margin targets (S-28.7): the company target, the minimum and a target per species. */
@RestController
@RequestMapping(ApiPaths.V1 + "/finance/profitability/margin-targets")
@Tag(name = "FR-49 Profitability")
public class MarginTargetController {

    private final MarginTargetService service;

    public MarginTargetController(MarginTargetService service) {
        this.service = service;
    }

    @GetMapping
    @RequirePermission(area = Area.INVOICES_PAYMENTS, action = Action.READ)
    @Operation(summary = "The margin targets in force")
    public MarginTargets current() {
        return service.current();
    }

    @PutMapping
    @RequirePermission(area = Area.INVOICES_PAYMENTS, action = Action.UPDATE)
    @Operation(summary = "Save the margin targets from today", description = "Earlier targets are kept with their dates.")
    public MarginTargets save(@Validated @RequestBody MarginTargets body) {
        return service.save(body);
    }
}
