package lk.timbertrack.licence.fr07_expiry_alerts.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.Map;
import lk.timbertrack.core.security.Action;
import lk.timbertrack.core.security.Area;
import lk.timbertrack.core.security.RequirePermission;
import lk.timbertrack.core.web.ActionRequest;
import lk.timbertrack.core.web.ApiPaths;
import lk.timbertrack.core.web.PageQuery;
import lk.timbertrack.core.web.PageResponse;
import lk.timbertrack.licence.fr07_expiry_alerts.api.dto.ExpiryAlertResponse;
import lk.timbertrack.licence.fr07_expiry_alerts.service.ExpiryAlertService;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * FR-07 Expiry alerts: REST endpoints for licence.expiry_alerts.
 * Controllers only translate HTTP to service calls. No business logic and no repositories here.
 * There is no DELETE endpoint on purpose (BR-09): records are cancelled, voided or adjusted instead.
 */
@RestController
@RequestMapping(ApiPaths.V1 + "/licence-permit/expiry")
@Tag(name = "FR-07 Expiry alerts")
public class ExpiryAlertController {

    private final ExpiryAlertService service;

    public ExpiryAlertController(ExpiryAlertService service) {
        this.service = service;
    }

    @GetMapping
    @RequirePermission(area = Area.LICENCES_PERMITS, action = Action.READ)
    @Operation(summary = "List expiry alerts", description = "1-based paging: page, pageSize (max 100), sort=field,asc|desc, q=search text, and any filter field as a query parameter.")
    public PageResponse<ExpiryAlertResponse> list(@ParameterObject PageQuery page, @RequestParam Map<String, String> params) {
        return service.list(page, params);
    }

    @GetMapping("/{id}")
    @RequirePermission(area = Area.LICENCES_PERMITS, action = Action.READ)
    @Operation(summary = "Get one expiry alert")
    public ExpiryAlertResponse get(@PathVariable Long id) {
        return service.get(id);
    }

    @PostMapping("/{id}/acknowledge")
    @RequirePermission(area = Area.LICENCES_PERMITS, action = Action.UPDATE)
    @Operation(summary = "Acknowledge an alert (set acknowledged_by to the current user)")
    public ExpiryAlertResponse acknowledge(@PathVariable Long id, @Validated @RequestBody ActionRequest body) {
        return service.acknowledge(id, body);
    }
}
