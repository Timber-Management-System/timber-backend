package lk.timbertrack.licence.fr07_expiry_alerts.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import lk.timbertrack.core.security.Action;
import lk.timbertrack.core.security.Area;
import lk.timbertrack.core.security.RequirePermission;
import lk.timbertrack.core.web.ApiPaths;
import lk.timbertrack.core.web.PageQuery;
import lk.timbertrack.core.web.PageResponse;
import lk.timbertrack.licence.fr07_expiry_alerts.api.dto.ExpiringDocumentView;
import lk.timbertrack.licence.fr07_expiry_alerts.api.dto.ExpiryAlertView;
import lk.timbertrack.licence.fr07_expiry_alerts.service.ExpiryAlertService;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** FR-07 expiry alerts (screen S-02.5). The alerts are raised by the daily job; the screen only reads and acknowledges. */
@RestController
@RequestMapping(ApiPaths.V1 + "/licence-permit/expiry")
@Tag(name = "FR-07 Expiry alerts")
public class ExpiryAlertController {

    private final ExpiryAlertService service;

    public ExpiryAlertController(ExpiryAlertService service) {
        this.service = service;
    }

    @GetMapping("/documents")
    @RequirePermission(area = Area.LICENCES_PERMITS, action = Action.READ)
    @Operation(summary = "Licences and permits with their expiry dates")
    public List<ExpiringDocumentView> documents() {
        return service.documents();
    }

    @GetMapping("/alerts")
    @RequirePermission(area = Area.LICENCES_PERMITS, action = Action.READ)
    @Operation(summary = "Every alert ever raised, newest first", description = "open=true: not acknowledged; open=false: acknowledged.")
    public PageResponse<ExpiryAlertView> alerts(@ParameterObject PageQuery page, @RequestParam(required = false) Boolean open) {
        return service.alerts(page, open);
    }

    @PostMapping("/alerts/{id}/acknowledge")
    @RequirePermission(area = Area.LICENCES_PERMITS, action = Action.UPDATE)
    @Operation(summary = "Acknowledge an alert (idempotent: the first person and time are kept)")
    public ExpiryAlertView acknowledge(@PathVariable Long id) {
        return service.acknowledge(id);
    }
}
