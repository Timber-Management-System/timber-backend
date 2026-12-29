package lk.timbertrack.site.fr14_replanting.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.time.LocalDate;
import lk.timbertrack.core.security.Action;
import lk.timbertrack.core.security.Area;
import lk.timbertrack.core.security.RequirePermission;
import lk.timbertrack.core.web.ApiPaths;
import lk.timbertrack.core.web.PageQuery;
import lk.timbertrack.core.web.PageResponse;
import lk.timbertrack.site.fr14_replanting.api.dto.ReplantingCancelRequest;
import lk.timbertrack.site.fr14_replanting.api.dto.ReplantingFormOptions;
import lk.timbertrack.site.fr14_replanting.api.dto.ReplantingInput;
import lk.timbertrack.site.fr14_replanting.api.dto.ReplantingView;
import lk.timbertrack.site.fr14_replanting.service.ReplantingService;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.format.annotation.DateTimeFormat;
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

/** FR-14 replanting (screen S-03.6). No delete (BR-09): a job is cancelled with a reason. */
@RestController
@RequestMapping(ApiPaths.V1 + "/site-tree/replanting")
@Tag(name = "FR-14 Replanting")
public class ReplantingController {

    private final ReplantingService service;

    public ReplantingController(ReplantingService service) {
        this.service = service;
    }

    @GetMapping
    @RequirePermission(area = Area.TREES_FELLING, action = Action.READ)
    @Operation(summary = "List planting jobs", description = "Newest first. q, status, siteLotId, from / to (planting date).")
    public PageResponse<ReplantingView> list(@ParameterObject PageQuery page, @RequestParam(required = false) String status,
            @RequestParam(required = false) Long siteLotId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return service.list(page, status, siteLotId, from, to);
    }

    @GetMapping("/form-options")
    @RequirePermission(area = Area.TREES_FELLING, action = Action.READ)
    @Operation(summary = "Lots, teams, species and supervisors for the form")
    public ReplantingFormOptions formOptions() {
        return service.formOptions();
    }

    @GetMapping("/{id}")
    @RequirePermission(area = Area.TREES_FELLING, action = Action.READ)
    @Operation(summary = "One planting job with its history")
    public ReplantingView get(@PathVariable Long id) {
        return service.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @RequirePermission(area = Area.TREES_FELLING, action = Action.CREATE)
    @Operation(summary = "Record a planting job")
    public ReplantingView create(@Validated @RequestBody ReplantingInput input) {
        return service.create(input);
    }

    @PutMapping("/{id}")
    @RequirePermission(area = Area.TREES_FELLING, action = Action.UPDATE)
    @Operation(summary = "Change a planting job", description = "reason of 10+ characters; 409 CANCELLED.")
    public ReplantingView update(@PathVariable Long id, @Validated @RequestBody ReplantingInput input) {
        return service.update(id, input);
    }

    @PostMapping("/{id}/cancel")
    @RequirePermission(area = Area.TREES_FELLING, action = Action.UPDATE)
    @Operation(summary = "Cancel a job that will not happen", description = "reason of 10+ characters; 409 COMPLETED / CANCELLED.")
    public ReplantingView cancel(@PathVariable Long id, @Validated @RequestBody ReplantingCancelRequest body) {
        return service.cancel(id, body.reason());
    }
}
