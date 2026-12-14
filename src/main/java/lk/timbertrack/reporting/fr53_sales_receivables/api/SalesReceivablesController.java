package lk.timbertrack.reporting.fr53_sales_receivables.api;

import com.fasterxml.jackson.databind.JsonNode;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.Map;
import lk.timbertrack.core.security.Action;
import lk.timbertrack.core.security.Area;
import lk.timbertrack.core.security.RequirePermission;
import lk.timbertrack.core.web.ApiPaths;
import lk.timbertrack.reporting.fr53_sales_receivables.service.SalesReceivablesService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** FR-53 Sales and receivables report: report, search, print and workflow endpoints (see SalesReceivablesService). */
@RestController
@RequestMapping(ApiPaths.V1)
@Tag(name = "FR-53 Sales and receivables report")
public class SalesReceivablesController {

    private final SalesReceivablesService service;

    public SalesReceivablesController(SalesReceivablesService service) {
        this.service = service;
    }

    @GetMapping("/reports/sales-receivables")
    @RequirePermission(area = Area.REPORTS, action = Action.READ)
    @Operation(summary = "Sales by period and customer; receivables ageing", description = "Not built yet: returns 501 NOT_IMPLEMENTED until FR-53 is done.")
    public JsonNode report(@RequestParam Map<String, String> params) {
        return service.report(params);
    }
}
