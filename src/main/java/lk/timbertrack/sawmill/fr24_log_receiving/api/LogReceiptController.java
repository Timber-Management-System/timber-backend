package lk.timbertrack.sawmill.fr24_log_receiving.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import java.util.Map;
import lk.timbertrack.core.security.Action;
import lk.timbertrack.core.security.Area;
import lk.timbertrack.core.security.RequirePermission;
import lk.timbertrack.core.web.ActionRequest;
import lk.timbertrack.core.web.ApiPaths;
import lk.timbertrack.core.web.OnCreate;
import lk.timbertrack.core.web.OnUpdate;
import lk.timbertrack.core.web.PageQuery;
import lk.timbertrack.core.web.PageResponse;
import lk.timbertrack.sawmill.fr24_log_receiving.api.dto.LogReceiptLineRequest;
import lk.timbertrack.sawmill.fr24_log_receiving.api.dto.LogReceiptLineResponse;
import lk.timbertrack.sawmill.fr24_log_receiving.api.dto.LogReceiptRequest;
import lk.timbertrack.sawmill.fr24_log_receiving.api.dto.LogReceiptResponse;
import lk.timbertrack.sawmill.fr24_log_receiving.service.LogReceiptService;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * FR-24 Log receiving: REST endpoints for sawmill.log_receipts.
 * Controllers only translate HTTP to service calls. No business logic and no repositories here.
 * There is no DELETE endpoint on purpose (BR-09): records are cancelled, voided or adjusted instead.
 */
@RestController
@RequestMapping(ApiPaths.V1 + "/sawmill/log-receiving")
@Tag(name = "FR-24 Log receiving")
public class LogReceiptController {

    private final LogReceiptService service;

    public LogReceiptController(LogReceiptService service) {
        this.service = service;
    }

    @GetMapping
    @RequirePermission(area = Area.PRODUCTION, action = Action.READ)
    @Operation(summary = "List log receipts", description = "1-based paging: page, pageSize (max 100), sort=field,asc|desc, q=search text, and any filter field as a query parameter.")
    public PageResponse<LogReceiptResponse> list(@ParameterObject PageQuery page, @RequestParam Map<String, String> params) {
        return service.list(page, params);
    }

    @GetMapping("/{id}")
    @RequirePermission(area = Area.PRODUCTION, action = Action.READ)
    @Operation(summary = "Get one log receipt")
    public LogReceiptResponse get(@PathVariable Long id) {
        return service.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @RequirePermission(area = Area.PRODUCTION, action = Action.CREATE)
    @Operation(summary = "Create a log receipt", description = "Send an Idempotency-Key header (UUID) so a retried request does not create a second row.")
    public LogReceiptResponse create(@Validated(OnCreate.class) @RequestBody LogReceiptRequest request) {
        return service.create(request);
    }

    @PutMapping("/{id}")
    @RequirePermission(area = Area.PRODUCTION, action = Action.UPDATE)
    @Operation(summary = "Update a log receipt", description = "Only non-null fields change. version must match (409 VERSION_CONFLICT if someone saved first).")
    public LogReceiptResponse update(@PathVariable Long id, @Validated(OnUpdate.class) @RequestBody LogReceiptRequest request) {
        return service.update(id, request);
    }

    @PostMapping("/{id}/confirm")
    @RequirePermission(area = Area.PRODUCTION, action = Action.UPDATE)
    @Operation(summary = "Confirm receipt (pending FR-17 and FR-31 integration)")
    public LogReceiptResponse confirm(@PathVariable Long id, @Validated @RequestBody ActionRequest body) {
        return service.confirm(id, body);
    }

    @GetMapping("/{id}/lines")
    @RequirePermission(area = Area.PRODUCTION, action = Action.READ)
    @Operation(summary = "List the lines of one log receipt")
    public List<LogReceiptLineResponse> listLines(@PathVariable Long id) {
        return service.listLines(id);
    }

    @PostMapping("/{id}/lines")
    @ResponseStatus(HttpStatus.CREATED)
    @RequirePermission(area = Area.PRODUCTION, action = Action.UPDATE)
    @Operation(summary = "Add a row to the lines of one log receipt")
    public LogReceiptLineResponse addLogReceiptLine(@PathVariable Long id, @Validated(OnCreate.class) @RequestBody LogReceiptLineRequest request) {
        return service.addLogReceiptLine(id, request);
    }

    @PostMapping("/{id}/lines/{lineId}/void")
    @RequirePermission(area = Area.PRODUCTION, action = Action.UPDATE)
    @Operation(summary = "Remove a verified log from an open receipt without deleting the record")
    public LogReceiptLineResponse voidLine(@PathVariable Long id, @PathVariable Long lineId,
            @Validated @RequestBody ActionRequest body) {
        return service.voidLine(id, lineId, body);
    }
}
