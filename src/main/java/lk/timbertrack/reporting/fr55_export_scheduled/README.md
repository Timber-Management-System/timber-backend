# FR-55 Export and scheduled reports

| | |
| --- | --- |
| Package | `src/main/java/lk/timbertrack/reporting/fr55_export_scheduled` |
| Java package | `lk.timbertrack.reporting.fr55_export_scheduled` |
| Frontend folder | `src/modules/reports/fr-55-export-scheduled` in timber-frontend |
| Branch | `feature/fr-55-export-scheduled` |
| Owner (week plan) | Lead B - @Pasinduteshan7 |
| Permission area | `REPORTS` |

## Endpoints

| Method | Path | Permission | What it does |
| --- | --- | --- | --- |
| GET | /api/v1/reports/schedules | REPORTS.READ | Every schedule, last changed first (the frontend's `Schedule[]`). |
| POST | /api/v1/reports/schedules | REPORTS.CREATE | Create (S-20.2). 201. |
| PUT | /api/v1/reports/schedules/{id} | REPORTS.UPDATE | Change; the owner stays. |
| POST | /api/v1/reports/schedules/{id}/pause | REPORTS.UPDATE | Pause. Schedules are never deleted, so their history stays (BR-09). |
| POST | /api/v1/reports/schedules/{id}/resume | REPORTS.UPDATE | Resume; the next run is set from now. |
| POST | /api/v1/reports/schedules/{id}/run | REPORTS.UPDATE | Run now or retry: render, e-mail, log. Returns the run. |
| GET | /api/v1/reports/runs | REPORTS.READ | The delivery log, newest first, at most 200 (the frontend's `ExportRun[]`). |
| POST | /api/v1/reports/runs/downloads | REPORTS.READ | Log a report downloaded in the browser ("Export now"): `{ reportId, format: PDF or CSV, rows, sizeBytes }`. 201 the entry; no file is kept. 422 `INVALID_REPORT`. |
| GET | /api/v1/reports/runs/{id}/file | REPORTS.READ | Download the file a run produced. |
| POST | /api/v1/reports/runs/{id}/share | REPORTS.UPDATE | A time-limited link to a delivered run's file: `{ days }` 1-30, default 7. 201 `{ id, token, path, expiresAt }`. |
| GET | /api/v1/reports/shared/{token} | signed in | Open a share link: the file. 404 unknown, 410 `LINK_EXPIRED` once expired or revoked. |

### Schedules (`service/ScheduleService.java`, the same checks as the frontend's `scheduleProblems()`)

| Field | Rule | Error |
| --- | --- | --- |
| `name` | required, at most 120 characters | 422 `NAME_REQUIRED` |
| `time` | `HH:mm`, Asia/Colombo | 422 `INVALID_TIME` |
| `frequency`, `day` | DAILY (day ignored, 0); WEEKLY 1 = Monday ... 7; MONTHLY 1-28 | 422 `INVALID_DAY` |
| `recipients` | addresses separated by commas, semicolons or spaces; stored unique and lower case; 1 to 10 | 422 `INVALID_EMAIL`, `RECIPIENT_REQUIRED`, `TOO_MANY_RECIPIENTS` |
| `reportId` | a report of the frontend catalog | 422 `INVALID_REPORT` |
| `format`, `coverage` | PDF, XLSX, CSV; PREVIOUS_DAY, PREVIOUS_WEEK, PREVIOUS_MONTH, SNAPSHOT | 400 `VALIDATION_FAILED` |

Create, change, pause and resume are audited. `nextRunAt` is the first run on or after now (a run at this minute counts).

### Runs (`service/ReportRunService.java`)

1. A run row is written as RUNNING with the period it covers. SNAPSHOT is the run date. The others are the previous day, week (Monday to Sunday) or month.
2. The report's `ReportRenderer` makes the file, in its own transaction.
3. The file is kept on the run (`content`, `file_name`, `content_type`, `size_bytes`, `row_count`). `admin.files` only takes PDF and images.
4. The file is e-mailed to the recipients as an attachment.
5. The run ends DELIVERED or FAILED with an `error`:

| Error | When |
| --- | --- |
| `NOT_AVAILABLE` | No renderer for the report yet. Never retried. |
| `RENDER_FAILED` | The report threw. |
| `MAILBOX_FULL` | The mail server answered 552, "mailbox full" or "quota". |
| `MAIL_FAILED` | Any other mail error, or no mail server configured. |

Renderers today:
- `inventory-ageing` (FR-52), `sales-receivables` (FR-53) and `profitability` (FR-49);
- `permit-utilization` (FR-50), `felling-production` (FR-51) and `traceability-audit` (FR-54);
- `expiry` (FR-07 documents, `service/ExpiryReportRenderer.java`).

A report FR adds one by implementing `reporting/common/service/ReportRenderer` as a Spring bean. Until then its runs end NOT_AVAILABLE.

### The job (`service/ReportScheduleJob.java`)

Every 5 minutes (ShedLock, one server at a time):
- runs every active schedule whose `next_run_at` has passed, as the Scheduler, then moves `next_run_at` to the next run strictly after now;
- retries the Scheduler's failed runs from the last day, 10 minutes after they failed, up to 3 attempts in all (`attempts`).

Each schedule runs in its own transaction, so one failure never stops the others. Off in tests (`timbertrack.jobs.enabled=false`); the test calls `runDue()`.

### Share links

- The token is 32 random bytes, shown once. Only its SHA-256 is stored in `reporting.shared_links`.
- Opening the link counts the access (`access_count`). The share is audited (`SHARE`).
- The link needs a signed-in user, because every `/api/**` path does (core SecurityConfig).

## Tables owned by this FR

`reporting.report_schedules`, `reporting.report_runs`, `reporting.shared_links`.
Migration `V2026_12_17_1200__fr55_export_scheduled.sql`:
- adds `coverage`, and the run's format, recipients and file;
- adds checks, marked NOT VALID so rows saved before this FR do not stop the migration.

## Tests

`src/test/java/lk/timbertrack/reporting/fr55_export_scheduled/ExportScheduledIntegrationTest.java`:
- a schedule run, e-mailed, downloaded and shared; the share link expiring;
- a full mailbox; a report not available yet; pause and resume;
- the job running a due schedule and retrying a failed run;
- every validation error, a change keeping the owner, and the roles without REPORTS create or update.
