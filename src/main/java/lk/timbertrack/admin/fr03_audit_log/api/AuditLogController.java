package lk.timbertrack.admin.fr03_audit_log.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.time.LocalDate;
import lk.timbertrack.admin.fr03_audit_log.api.dto.AuditEntryResponse;
import lk.timbertrack.admin.fr03_audit_log.api.dto.AuditLogFilter;
import lk.timbertrack.admin.fr03_audit_log.api.dto.AuditSummaryResponse;
import lk.timbertrack.admin.fr03_audit_log.service.AuditLogQueryService;
import lk.timbertrack.core.security.Action;
import lk.timbertrack.core.security.Area;
import lk.timbertrack.core.security.RequirePermission;
import lk.timbertrack.core.time.CompanyClock;
import lk.timbertrack.core.web.ApiPaths;
import lk.timbertrack.core.web.PageQuery;
import lk.timbertrack.core.web.PageResponse;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * FR-03 Audit log (read only). Contract: timber-frontend docs/api/audit-log.md.
 * There is no create, update or delete endpoint: rows are written by the backend only (FR-03.2, BR-09).
 */
@RestController
@RequestMapping(ApiPaths.V1 + "/audit-logs")
@Tag(name = "FR-03 Audit log")
public class AuditLogController {

    private final AuditLogQueryService service;

    public AuditLogController(AuditLogQueryService service) {
        this.service = service;
    }

    @GetMapping
    @RequirePermission(area = Area.USERS_SETTINGS, action = Action.READ)
    @Operation(summary = "List audit entries, newest first",
            description = "Filters: q, dateFrom, dateTo (yyyy-mm-dd, Colombo days, inclusive), user, module, "
                    + "action (CREATE, UPDATE, DELETE, APPROVE, LOGIN), recordId. Paging: page (1-based), pageSize (max 100).")
    public PageResponse<AuditEntryResponse> list(
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer pageSize,
            @RequestParam(required = false) String q,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateFrom,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateTo,
            @RequestParam(required = false) String user,
            @RequestParam(required = false) String module,
            @RequestParam(required = false) String action,
            @RequestParam(required = false) String recordId) {
        return service.search(new AuditLogFilter(q, dateFrom, dateTo, user, module, action, recordId),
                new PageQuery(page, pageSize, null, null));
    }

    @GetMapping("/summary")
    @RequirePermission(area = Area.USERS_SETTINGS, action = Action.READ)
    @Operation(summary = "Counts for the filter: events, distinct users, updates, approvals (FR-03.5)")
    public AuditSummaryResponse summary(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateFrom,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateTo,
            @RequestParam(required = false) String user,
            @RequestParam(required = false) String module,
            @RequestParam(required = false) String action,
            @RequestParam(required = false) String recordId) {
        return service.summary(new AuditLogFilter(q, dateFrom, dateTo, user, module, action, recordId));
    }

    @GetMapping(value = "/export", produces = "text/csv")
    @RequirePermission(area = Area.USERS_SETTINGS, action = Action.READ)
    @Operation(summary = "Download the filtered audit log as CSV (FR-03.4)",
            description = "Same filters as the list, no paging. UTF-8 with BOM, at most 50,000 rows. The export is audited.")
    public ResponseEntity<byte[]> export(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateFrom,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateTo,
            @RequestParam(required = false) String user,
            @RequestParam(required = false) String module,
            @RequestParam(required = false) String action,
            @RequestParam(required = false) String recordId) {
        byte[] csv = service.exportCsv(new AuditLogFilter(q, dateFrom, dateTo, user, module, action, recordId));
        return ResponseEntity.ok()
                .contentType(new MediaType("text", "csv", java.nio.charset.StandardCharsets.UTF_8))
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                        .filename("audit-log-" + CompanyClock.today() + ".csv").build().toString())
                .header("X-Content-Type-Options", "nosniff")
                .body(csv);
    }

    @GetMapping("/{id}")
    @RequirePermission(area = Area.USERS_SETTINGS, action = Action.READ)
    @Operation(summary = "Get one audit entry")
    public AuditEntryResponse get(@PathVariable Long id) {
        return service.get(id);
    }
}
