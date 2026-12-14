package lk.timbertrack.licence.fr06_quota_tracking.api;

import com.fasterxml.jackson.databind.JsonNode;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.Map;
import lk.timbertrack.core.security.Action;
import lk.timbertrack.core.security.Area;
import lk.timbertrack.core.security.RequirePermission;
import lk.timbertrack.core.web.ApiPaths;
import lk.timbertrack.licence.fr06_quota_tracking.service.QuotaTrackingExtrasService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** FR-06 Quota tracking: report, search, print and workflow endpoints (see QuotaTrackingExtrasService). */
@RestController
@RequestMapping(ApiPaths.V1)
@Tag(name = "FR-06 Quota tracking")
public class QuotaTrackingExtrasController {

    private final QuotaTrackingExtrasService service;

    public QuotaTrackingExtrasController(QuotaTrackingExtrasService service) {
        this.service = service;
    }

    @GetMapping("/licence-permit/quota/summary")
    @RequirePermission(area = Area.LICENCES_PERMITS, action = Action.READ)
    @Operation(summary = "Quota used vs", description = "Not built yet: returns 501 NOT_IMPLEMENTED until FR-06 is done.")
    public JsonNode summary(@RequestParam Map<String, String> params) {
        return service.summary(params);
    }
}
