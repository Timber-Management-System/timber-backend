# FR-55 Export and scheduled reports

| | |
| --- | --- |
| Package | `src/main/java/lk/timbertrack/reporting/fr55_export_scheduled` |
| Java package | `lk.timbertrack.reporting.fr55_export_scheduled` |
| Frontend folder | `src/modules/reports/fr-55-export-scheduled` in timber-frontend |
| Branch | `feature/fr-55-export-scheduled` |
| Owner (week plan) | Lead B - @Pasinduteshan7 |
| Permission area | `REPORTS` |

Read [docs/16-developer-guide.md](../../../../../../../docs/16-developer-guide.md) (step-by-step guide) first if this is your first FR.

## Endpoints

"Works" = already runs end to end (try it in Swagger UI). "Works + TODO checks" = runs, but the business checks marked TODO
are still yours to add. "501 TODO" = returns `501 NOT_IMPLEMENTED` until you build it.

| Method | Path | Permission | State | What it does |
| --- | --- | --- | --- | --- |
| GET | /api/v1/reports/schedules | REPORTS.READ | Works | List reporting.report_schedules (paging, filters, sort, q) |
| GET | /api/v1/reports/schedules/{id} | REPORTS.READ | Works | Get one row |
| POST | /api/v1/reports/schedules | REPORTS.CREATE | Works + TODO checks | Create (beforeCreate hook) |
| PUT | /api/v1/reports/schedules/{id} | REPORTS.UPDATE | Works + TODO checks | Partial update with version (beforeUpdate hook) |
| GET | /api/v1/reports/runs | REPORTS.READ | Works | List reporting.report_runs (paging, filters, sort, q) |
| GET | /api/v1/reports/runs/{id} | REPORTS.READ | Works | Get one row |
| POST | /api/v1/reports/runs/{id}/share | REPORTS.UPDATE | 501 TODO | Create a time-limited share link (store only the SHA-256 of the token in shared_links). |
| POST | /api/v1/reports/schedules/{id}/run-now | REPORTS.UPDATE | 501 TODO | Run a schedule immediately. |

## Tables owned by this FR

| Table | Entity | File |
| --- | --- | --- |
| `reporting.report_schedules` | `ReportSchedule` | `domain/ReportSchedule.java` |
| `reporting.report_runs` | `ReportRun` | `domain/ReportRun.java` |
| `reporting.shared_links` | `SharedLink` | `domain/SharedLink.java` |

The columns are in `src/main/resources/db/migration/V2026_12_14_09xx__reporting_tables.sql`.
Need a new column? Add a **new** migration (docs/06-database-guide.md), then add the field to the entity, the DTOs and the mapper.

## Business rules

No business rule is owned by this FR.

Call the rule class from your service. Never copy its logic.

## Your TODO list

- [ ] `service/ReportScheduleService.java` → `beforeCreate`: check the new row against the business rules for this FR.
- [ ] `service/ReportScheduleService.java` → `beforeUpdate`: block changes the current status does not allow.
- [ ] `service/ExportScheduledExtrasService.java` → `share` (now 501): Create a time-limited share link (store only the SHA-256 of the token in shared_links). Replace `JsonNode` with a DTO record.
- [ ] `service/ExportScheduledExtrasService.java` → `runNow` (now 501): Run a schedule immediately. Replace `JsonNode` with a DTO record.
- [ ] `service/ReportScheduleJob.java`: Every 5 minutes: find active report_schedules with next_run_at <= now, insert a QUEUED report_runs row, build the file, email the recipients, set DELIVERED or FAILED (retry up to 3 attempts), move next_run_at forward.
- [ ] Tests: add `src/test/java/lk/timbertrack/reporting/fr55_export_scheduled/` tests for every endpoint you finish (see docs/08-testing.md).

Find every place quickly: search the package for `TODO(FR-55)` and `NotImplementedYetException`.

## Folder layout

```
fr55_export_scheduled/
├── api/          controllers (HTTP only) and api/dto (request and response records)
├── service/      business logic, mappers, scheduled job
├── domain/       JPA entities (one per table this FR owns)
└── repository/   Spring Data repositories (only services use them)
```

## Done when

- Every TODO above is ticked, and no `NotImplementedYetException` is left in this package.
- `./mvnw verify` passes, with tests for the happy path and each error case.
- The frontend screen in `src/modules/reports/fr-55-export-scheduled` works against your endpoints.
