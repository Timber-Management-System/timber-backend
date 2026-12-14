# WR-02 Dashboards (WR-02)

| | |
| --- | --- |
| Package | `src/main/java/lk/timbertrack/reporting/wr02_dashboard` |
| Java package | `lk.timbertrack.reporting.wr02_dashboard` |
| Frontend folder | `src/app/(app)/dashboard` in timber-frontend |
| Branch | `feature/wr-02-dashboard` |
| Owner (week plan) | Lead B - @Pasinduteshan7 |
| Permission area | any signed-in user (rows are limited to the current user) |

Read [docs/16-developer-guide.md](../../../../../../../docs/16-developer-guide.md) (step-by-step guide) first if this is your first FR.

## Endpoints

"Works" = already runs end to end (try it in Swagger UI). "Works + TODO checks" = runs, but the business checks marked TODO
are still yours to add. "501 TODO" = returns `501 NOT_IMPLEMENTED` until you build it.

| Method | Path | Permission | State | What it does |
| --- | --- | --- | --- | --- |
| GET | /api/v1/dashboard | signed in | 501 TODO | KPI cards for the signed-in user's role: permits expiring, quota used, trips in transit, stock m3, overdue invoices. |

## Tables owned by this FR

None. This FR reads tables owned by other FRs through their services or with read-only SQL (JdbcTemplate) in its own service.

The columns are in `src/main/resources/db/migration/V2026_12_14_09xx__reporting_tables.sql`.
Need a new column? Add a **new** migration (docs/06-database-guide.md), then add the field to the entity, the DTOs and the mapper.

## Business rules

No business rule is owned by this FR.

Call the rule class from your service. Never copy its logic.

## Your TODO list

- [ ] `service/DashboardService.java` → `dashboard` (now 501): KPI cards for the signed-in user's role: permits expiring, quota used, trips in transit, stock m3, overdue invoices. Replace `JsonNode` with a DTO record.
- [ ] Tests: add `src/test/java/lk/timbertrack/reporting/wr02_dashboard/` tests for every endpoint you finish (see docs/08-testing.md).

Find every place quickly: search the package for `TODO(WR-02)` and `NotImplementedYetException`.

## Folder layout

```
wr02_dashboard/
├── api/          controllers (HTTP only) and api/dto (request and response records)
├── service/      business logic, mappers
├── domain/       JPA entities (one per table this FR owns)
└── repository/   Spring Data repositories (only services use them)
```

## Done when

- Every TODO above is ticked, and no `NotImplementedYetException` is left in this package.
- `./mvnw verify` passes, with tests for the happy path and each error case.
- The frontend screen in `src/app/(app)/dashboard` works against your endpoints.
