package lk.timbertrack.inventory.fr33_traceability.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.Map;
import lk.timbertrack.core.security.Action;
import lk.timbertrack.core.security.Area;
import lk.timbertrack.core.security.RequirePermission;
import lk.timbertrack.core.web.ApiPaths;
import lk.timbertrack.inventory.fr33_traceability.api.dto.TraceabilitySearchResponse;
import lk.timbertrack.inventory.fr33_traceability.service.TraceabilityService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** FR-33 Traceability: report, search, print and workflow endpoints (see TraceabilityService). */
@RestController
@RequestMapping(ApiPaths.V1)
@Tag(name = "FR-33 Traceability")
public class TraceabilityController {

    private final TraceabilityService service;

    public TraceabilityController(TraceabilityService service) {
        this.service = service;
    }

    @GetMapping("/inventory/traceability/search")
    @RequirePermission(area = Area.INVENTORY, action = Action.READ)
    @Operation(summary = "Search by log number, batch, invoice or QR code and return the chain of custody: permit, tree, log, trip, receipt, processing order, output batch, dispatch, invoice")
    public TraceabilitySearchResponse search(@RequestParam Map<String, String> params) {
        return service.search(params);
    }
}
