package lk.timbertrack.reporting.wr02_dashboard.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lk.timbertrack.core.web.ApiPaths;
import lk.timbertrack.reporting.wr02_dashboard.api.dto.DashboardView;
import lk.timbertrack.reporting.wr02_dashboard.service.DashboardService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** WR-02 Dashboards (WR-02): the signed-in user's dashboard. */
@RestController
@RequestMapping(ApiPaths.V1)
@Tag(name = "WR-02 Dashboards (WR-02)")
public class DashboardController {

    private final DashboardService service;

    public DashboardController(DashboardService service) {
        this.service = service;
    }

    @GetMapping("/dashboard")
    @Operation(summary = "KPI cards and widgets for the signed-in user's role")
    public DashboardView dashboard() {
        return service.dashboard();
    }
}
