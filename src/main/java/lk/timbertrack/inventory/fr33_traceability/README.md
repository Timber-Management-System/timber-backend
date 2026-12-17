# FR-33 Traceability

| | |
| --- | --- |
| Package | `src/main/java/lk/timbertrack/inventory/fr33_traceability` |
| Java package | `lk.timbertrack.inventory.fr33_traceability` |
| Frontend folder | `src/modules/inventory/fr-33-traceability` in timber-frontend |
| Branch | `feature/fr-33-traceability` |
| Owner (week plan) | D10 |
| Permission area | `INVENTORY` |

Read [docs/16-developer-guide.md](../../../../../../../docs/16-developer-guide.md) (step-by-step guide) first if this is your first FR.

## Endpoints

"Works" = already runs end to end (try it in Swagger UI). "Works + TODO checks" = runs, but the business checks marked TODO
are still yours to add. "501 TODO" = returns `501 NOT_IMPLEMENTED` until you build it.

| Method | Path | Permission | State | What it does |
| --- | --- | --- | --- | --- |
| GET | /api/v1/inventory/traceability/search | INVENTORY.READ | Works | Search (`q`, or `logNo`, `qrCode`, `batchNo`, `invoiceNo`) by log, QR code, batch, invoice, felling permit or tree tag (partial match, up to 50 logs) and return the chain of custody: permit, tree, log, trip, receipt, processing order, output batch, dispatch, invoice. |

## Tables owned by this FR

None. This FR reads tables owned by other FRs through their services or with read-only SQL (JdbcTemplate) in its own service.

The columns are in `src/main/resources/db/migration/V2026_12_14_09xx__reporting_tables.sql`.
Need a new column? Add a **new** migration (docs/06-database-guide.md), then add the field to the entity, the DTOs and the mapper.

## Business rules

- **BR-03** every log links back to a felled tree and its permit: `businessrules/br03_log_traceability/LogTraceabilityRule.java`.
  A log with a broken link is still returned (an auditor has to see it) with `br03Compliant: false`.

Call the rule class from your service. Never copy its logic.

## Your TODO list

- [x] `service/TraceabilityService.java` → `search` (now 501): Search by log number, batch, invoice or QR code and return the chain of custody: permit, tree, log, trip, receipt, processing order, output batch, dispatch, invoice. Replace `JsonNode` with a DTO record.
- [x] Tests: add `src/test/java/lk/timbertrack/inventory/fr33_traceability/` tests for every endpoint you finish (see docs/08-testing.md).

Find every place quickly: search the package for `TODO(FR-33)` and `NotImplementedYetException`.

## Folder layout

```
fr33_traceability/
├── api/          controllers (HTTP only) and api/dto (request and response records)
├── service/      business logic, mappers
├── domain/       JPA entities (one per table this FR owns)
└── repository/   Spring Data repositories (only services use them)
```

## Done when

- Every TODO above is ticked, and no `NotImplementedYetException` is left in this package.
- `./mvnw verify` passes, with tests for the happy path and each error case.
- The frontend screen in `src/modules/inventory/fr-33-traceability` works against your endpoints.
