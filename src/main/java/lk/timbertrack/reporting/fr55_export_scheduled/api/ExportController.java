package lk.timbertrack.reporting.fr55_export_scheduled.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import lk.timbertrack.core.security.Action;
import lk.timbertrack.core.security.Area;
import lk.timbertrack.core.security.RequirePermission;
import lk.timbertrack.core.web.ApiPaths;
import lk.timbertrack.reporting.common.service.ReportRenderer;
import lk.timbertrack.reporting.fr55_export_scheduled.api.dto.DownloadInput;
import lk.timbertrack.reporting.fr55_export_scheduled.api.dto.RunView;
import lk.timbertrack.reporting.fr55_export_scheduled.api.dto.ScheduleInput;
import lk.timbertrack.reporting.fr55_export_scheduled.api.dto.ScheduleView;
import lk.timbertrack.reporting.fr55_export_scheduled.api.dto.ShareLinkInput;
import lk.timbertrack.reporting.fr55_export_scheduled.api.dto.ShareLinkView;
import lk.timbertrack.reporting.fr55_export_scheduled.service.ReportRunService;
import lk.timbertrack.reporting.fr55_export_scheduled.service.ScheduleService;
import lk.timbertrack.reporting.fr55_export_scheduled.service.ShareLinkService;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** FR-55 Export and scheduled reports: schedules, their delivery log, files and share links. */
@RestController
@RequestMapping(ApiPaths.V1 + "/reports")
@Tag(name = "FR-55 Export and scheduled reports")
public class ExportController {

    private final ScheduleService schedules;
    private final ReportRunService runs;
    private final ShareLinkService links;

    public ExportController(ScheduleService schedules, ReportRunService runs, ShareLinkService links) {
        this.schedules = schedules;
        this.runs = runs;
        this.links = links;
    }

    @GetMapping("/schedules")
    @RequirePermission(area = Area.REPORTS, action = Action.READ)
    @Operation(summary = "Every schedule, last changed first")
    public List<ScheduleView> schedules() {
        return schedules.list();
    }

    @PostMapping("/schedules")
    @ResponseStatus(HttpStatus.CREATED)
    @RequirePermission(area = Area.REPORTS, action = Action.CREATE)
    @Operation(summary = "Create a schedule (S-20.2)", description = "422 NAME_REQUIRED, INVALID_TIME, INVALID_DAY, INVALID_EMAIL, "
            + "RECIPIENT_REQUIRED, TOO_MANY_RECIPIENTS, INVALID_REPORT; 400 for an unknown format, frequency or coverage.")
    public ScheduleView create(@RequestBody ScheduleInput in) {
        return schedules.create(in);
    }

    @PutMapping("/schedules/{id}")
    @RequirePermission(area = Area.REPORTS, action = Action.UPDATE)
    @Operation(summary = "Change a schedule", description = "The same checks as create. The owner stays.")
    public ScheduleView update(@PathVariable long id, @RequestBody ScheduleInput in) {
        return schedules.update(id, in);
    }

    @PostMapping("/schedules/{id}/pause")
    @RequirePermission(area = Area.REPORTS, action = Action.UPDATE)
    @Operation(summary = "Pause a schedule (schedules are never deleted, BR-09)")
    public ScheduleView pause(@PathVariable long id) {
        return schedules.setActive(id, false);
    }

    @PostMapping("/schedules/{id}/resume")
    @RequirePermission(area = Area.REPORTS, action = Action.UPDATE)
    @Operation(summary = "Resume a schedule; the next run is set from now")
    public ScheduleView resume(@PathVariable long id) {
        return schedules.setActive(id, true);
    }

    @PostMapping("/schedules/{id}/run")
    @RequirePermission(area = Area.REPORTS, action = Action.UPDATE)
    @Operation(summary = "Run now or retry: render, e-mail and log a run",
            description = "Returns the run: DELIVERED, or FAILED with error NOT_AVAILABLE, RENDER_FAILED, MAILBOX_FULL or MAIL_FAILED.")
    public RunView run(@PathVariable long id) {
        return runs.runNow(id);
    }

    @GetMapping("/runs")
    @RequirePermission(area = Area.REPORTS, action = Action.READ)
    @Operation(summary = "The delivery log, newest first (at most 200)")
    public List<RunView> runs() {
        return runs.list();
    }

    @PostMapping("/runs/downloads")
    @ResponseStatus(HttpStatus.CREATED)
    @RequirePermission(area = Area.REPORTS, action = Action.READ)
    @Operation(summary = "Log a report downloaded in the browser",
            description = "Adds a DELIVERED entry with no file to the delivery log. 422 INVALID_REPORT.")
    public RunView downloaded(@Valid @RequestBody DownloadInput in) {
        return runs.recordDownload(in);
    }

    @GetMapping("/runs/{id}/file")
    @RequirePermission(area = Area.REPORTS, action = Action.READ)
    @Operation(summary = "Download the file a run produced")
    public ResponseEntity<byte[]> file(@PathVariable long id) {
        return download(runs.file(id));
    }

    @PostMapping("/runs/{id}/share")
    @ResponseStatus(HttpStatus.CREATED)
    @RequirePermission(area = Area.REPORTS, action = Action.UPDATE)
    @Operation(summary = "A time-limited link to a delivered run's file (1-30 days, default 7)",
            description = "The token is shown once; only its SHA-256 is stored. 409 INVALID_STATUS unless the run was delivered.")
    public ShareLinkView share(@PathVariable long id, @RequestBody(required = false) ShareLinkInput in) {
        return links.create(id, in == null ? null : in.days());
    }

    @GetMapping("/shared/{token}")
    @Operation(summary = "Open a share link (signed-in users)", description = "404 for an unknown token, 410 LINK_EXPIRED once expired or revoked.")
    public ResponseEntity<byte[]> shared(@PathVariable String token) {
        return download(links.open(token));
    }

    private static ResponseEntity<byte[]> download(ReportRenderer.Rendered file) {
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(file.contentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(file.fileName()).build().toString())
                .header("X-Content-Type-Options", "nosniff")
                .body(file.content());
    }
}
