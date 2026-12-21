package lk.timbertrack.felling.fr17_log_tags.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.Map;
import lk.timbertrack.core.security.Action;
import lk.timbertrack.core.security.Area;
import lk.timbertrack.core.security.RequirePermission;
import lk.timbertrack.core.web.ApiPaths;
import lk.timbertrack.core.web.PageQuery;
import lk.timbertrack.core.web.PageResponse;
import lk.timbertrack.felling.fr17_log_tags.api.dto.LogPieceInput;
import lk.timbertrack.felling.fr17_log_tags.api.dto.LogReasonRequest;
import lk.timbertrack.felling.fr17_log_tags.api.dto.LogTagView;
import lk.timbertrack.felling.fr17_log_tags.api.dto.PrintedRequest;
import lk.timbertrack.felling.fr17_log_tags.service.LogTagService;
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
 * FR-17 Log tags: the endpoints the log tags page uses (see LogTagService). Logs are created by tagging a felled tree
 * (POST /felling/felled-trees/{id}/logs). There is no DELETE endpoint on purpose (BR-09): a wrong log is voided.
 */
@RestController
@RequestMapping(ApiPaths.V1 + "/felling/logs")
@Tag(name = "FR-17 Log tags")
public class TimberLogController {

    private final LogTagService service;

    public TimberLogController(LogTagService service) {
        this.service = service;
    }

    @GetMapping
    @RequirePermission(area = Area.TREES_FELLING, action = Action.READ)
    @Operation(summary = "List log tags", description = "Newest first. Filters: q, status (ACTIVE / VOIDED), felledRecordId.")
    public PageResponse<LogTagView> list(@ParameterObject PageQuery page, @RequestParam Map<String, String> params) {
        return service.list(page, params);
    }

    @GetMapping("/{id}")
    @RequirePermission(area = Area.TREES_FELLING, action = Action.READ)
    @Operation(summary = "Get one log tag with its history")
    public LogTagView get(@PathVariable Long id) {
        return service.get(id);
    }

    @PutMapping("/{id}")
    @RequirePermission(area = Area.TREES_FELLING, action = Action.UPDATE)
    @Operation(summary = "Correct the size of a log", description = "Needs a reason (10+ characters). 409 MOVED once the log left the site.")
    public LogTagView correct(@PathVariable Long id, @Validated @RequestBody LogPieceInput request) {
        return service.correct(id, request);
    }

    @PostMapping("/{id}/void")
    @RequirePermission(area = Area.TREES_FELLING, action = Action.UPDATE)
    @Operation(summary = "Void a log tagged by mistake", description = "Needs a reason (10+ characters). The log ID is never reused.")
    public LogTagView voidLog(@PathVariable Long id, @Validated @RequestBody LogReasonRequest request) {
        return service.voidLog(id, request.reason());
    }

    @PostMapping("/printed")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @RequirePermission(area = Area.TREES_FELLING, action = Action.READ)
    @Operation(summary = "Record that these QR tags were printed")
    public void printed(@Validated @RequestBody PrintedRequest request) {
        service.printed(request.ids());
    }
}
