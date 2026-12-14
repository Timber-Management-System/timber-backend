package lk.timbertrack.finance.fr46_costing.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.Map;
import lk.timbertrack.core.security.Action;
import lk.timbertrack.core.security.Area;
import lk.timbertrack.core.security.RequirePermission;
import lk.timbertrack.core.web.ApiPaths;
import lk.timbertrack.core.web.PageQuery;
import lk.timbertrack.core.web.PageResponse;
import lk.timbertrack.finance.fr46_costing.api.dto.CostEntryResponse;
import lk.timbertrack.finance.fr46_costing.service.CostEntryService;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * FR-46 Costing: REST endpoints for finance.cost_entries.
 * Controllers only translate HTTP to service calls. No business logic and no repositories here.
 * There is no DELETE endpoint on purpose (BR-09): records are cancelled, voided or adjusted instead.
 */
@RestController
@RequestMapping(ApiPaths.V1 + "/finance/costing/entries")
@Tag(name = "FR-46 Costing")
public class CostEntryController {

    private final CostEntryService service;

    public CostEntryController(CostEntryService service) {
        this.service = service;
    }

    @GetMapping
    @RequirePermission(area = Area.INVOICES_PAYMENTS, action = Action.READ)
    @Operation(summary = "List cost entries", description = "1-based paging: page, pageSize (max 100), sort=field,asc|desc, q=search text, and any filter field as a query parameter.")
    public PageResponse<CostEntryResponse> list(@ParameterObject PageQuery page, @RequestParam Map<String, String> params) {
        return service.list(page, params);
    }

    @GetMapping("/{id}")
    @RequirePermission(area = Area.INVOICES_PAYMENTS, action = Action.READ)
    @Operation(summary = "Get one cost entry")
    public CostEntryResponse get(@PathVariable Long id) {
        return service.get(id);
    }
}
