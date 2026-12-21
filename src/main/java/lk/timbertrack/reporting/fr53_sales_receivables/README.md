# FR-53 Sales and receivables report

| | |
| --- | --- |
| Package | `src/main/java/lk/timbertrack/reporting/fr53_sales_receivables` |
| Java package | `lk.timbertrack.reporting.fr53_sales_receivables` |
| Frontend folder | `src/modules/reports/fr-53-sales-receivables` in timber-frontend |
| Branch | `feature/fr-53-sales-receivables` |
| Owner (week plan) | D18 |
| Permission area | `REPORTS` |

Read [docs/16-developer-guide.md](../../../../../../../docs/16-developer-guide.md) (step-by-step guide) first if this is your first FR.

## Endpoints

"Works" = already runs end to end (try it in Swagger UI). "Works + TODO checks" = runs, but the business checks marked TODO
are still yours to add. "501 TODO" = returns `501 NOT_IMPLEMENTED` until you build it.

| Method | Path | Permission | State | What it does |
| --- | --- | --- | --- | --- |
| GET | /api/v1/reports/sales-receivables | REPORTS.READ | Works | The customer ledger (customers, invoices with lines, payments with allocations, credit notes, orders). The frontend works out sales totals, ageing buckets and trend. |

## Tables owned by this FR

None. This FR reads tables owned by other FRs through their services or with read-only SQL (JdbcTemplate) in its own service.

The columns are in `src/main/resources/db/migration/V2026_12_14_09xx__reporting_tables.sql`.
Need a new column? Add a **new** migration (docs/06-database-guide.md), then add the field to the entity, the DTOs and the mapper.

## Business rules

No business rule is owned by this FR.

Call the rule class from your service. Never copy its logic.

## Your TODO list

- [x] `service/SalesReceivablesService.java` → `report`: returns the shared customer ledger from `SalesLedgerService` (`SalesLedgerView`).
- [x] Tests: `src/test/java/lk/timbertrack/reporting/fr53_sales_receivables/SalesReceivablesApiTest.java` covers the ledger data and the 403 for a role without `REPORTS.READ`.

Find every place quickly: search the package for `TODO(FR-53)` and `NotImplementedYetException`.

## Folder layout

```
fr53_sales_receivables/
├── api/          controllers (HTTP only) and api/dto (request and response records)
├── service/      business logic, mappers
├── domain/       JPA entities (one per table this FR owns)
└── repository/   Spring Data repositories (only services use them)
```

## Done when

- Every TODO above is ticked, and no `NotImplementedYetException` is left in this package.
- `./mvnw verify` passes, with tests for the happy path and each error case.
- The frontend screen in `src/modules/reports/fr-53-sales-receivables` works against your endpoints.
