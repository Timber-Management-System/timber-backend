package lk.timbertrack.reporting.wr02_dashboard.api;

import com.fasterxml.jackson.databind.JsonNode;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.Map;
import lk.timbertrack.core.web.ApiPaths;
import lk.timbertrack.reporting.wr02_dashboard.service.DashboardService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** WR-02 Dashboards (WR-02): report, search, print and workflow endpoints (see DashboardService). */
@RestController
@RequestMapping(ApiPaths.V1)
@Tag(name = "WR-02 Dashboards (WR-02)")
public class DashboardController {

    private final DashboardService service;

    public DashboardController(DashboardService service) {
        this.service = service;
    }

    @GetMapping("/dashboard")
    @Operation(summary = "KPI cards for the signed-in user's role: permits expiring, quota used, trips in transit, stock m3, overdue invoices", description = "Not built yet: returns 501 NOT_IMPLEMENTED until WR-02 is done.")
    public JsonNode dashboard(@RequestParam Map<String, String> params) {
        return service.dashboard(params);
    }
}
