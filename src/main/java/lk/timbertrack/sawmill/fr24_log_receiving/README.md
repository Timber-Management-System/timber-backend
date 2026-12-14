# FR-24 Log receiving

| | |
| --- | --- |
| Package | `src/main/java/lk/timbertrack/sawmill/fr24_log_receiving` |
| Java package | `lk.timbertrack.sawmill.fr24_log_receiving` |
| Frontend folder | `src/modules/sawmill/fr-24-log-receiving` in timber-frontend |
| Branch | `feature/fr-24-log-receiving` |
| Owner (week plan) | D13 |
| Permission area | `PRODUCTION` |

Read [docs/16-developer-guide.md](../../../../../../../docs/16-developer-guide.md) (step-by-step guide) first if this is your first FR.

## Endpoints

"Works" = already runs end to end (try it in Swagger UI). "Works + TODO checks" = runs, but the business checks marked TODO
are still yours to add. "501 TODO" = returns `501 NOT_IMPLEMENTED` until you build it.

| Method | Path | Permission | State | What it does |
| --- | --- | --- | --- | --- |
| GET | /api/v1/sawmill/log-receiving | PRODUCTION.READ | Works | List sawmill.log_receipts (paging, filters, sort, q) |
| GET | /api/v1/sawmill/log-receiving/{id} | PRODUCTION.READ | Works | Get one row |
| POST | /api/v1/sawmill/log-receiving | PRODUCTION.CREATE | Works + TODO checks | Create (beforeCreate hook) |
| PUT | /api/v1/sawmill/log-receiving/{id} | PRODUCTION.UPDATE | Works + TODO checks | Partial update with version (beforeUpdate hook) |
| POST | /api/v1/sawmill/log-receiving/{id}/confirm | PRODUCTION.UPDATE | Works + TODO checks | DRAFT → CONFIRMED. Confirm receipt: BR-03 every line has a traceable log; set each log RECEIVED; post a RECEIPT stock movement per log (FR-31). |
| GET | /api/v1/sawmill/log-receiving/{id}/lines | PRODUCTION.READ | Works | List sawmill.log_receipt_lines |
| POST | /api/v1/sawmill/log-receiving/{id}/lines | PRODUCTION.UPDATE | Works + TODO checks | Add a sawmill.log_receipt_lines row |

## Tables owned by this FR

| Table | Entity | File |
| --- | --- | --- |
| `sawmill.log_receipts` | `LogReceipt` | `domain/LogReceipt.java` |
| `sawmill.log_receipt_lines` | `LogReceiptLine` | `domain/LogReceiptLine.java` |

The columns are in `src/main/resources/db/migration/V2026_12_14_09xx__sawmill_tables.sql`.
Need a new column? Add a **new** migration (docs/06-database-guide.md), then add the field to the entity, the DTOs and the mapper.

## Business rules

- **BR-03** every log links back to a felled tree and its permit: `businessrules/br03_log_traceability/LogTraceabilityRule.java`
- **BR-13** one approved volume formula (Smalian / Huber / Newton) and rounding for every m³: `businessrules/br13_volume_method/VolumeCalculator.java`

Call the rule class from your service. Never copy its logic.

## Your TODO list

- [ ] `service/LogReceiptService.java` → `beforeCreate`: check the new row against the business rules for this FR.
- [ ] `service/LogReceiptService.java` → `beforeUpdate`: block changes the current status does not allow.
- [ ] `service/LogReceiptService.java` → `confirm`: call BR-03 before the status changes. Confirm receipt: BR-03 every line has a traceable log; set each log RECEIVED; post a RECEIPT stock movement per log (FR-31).
- [ ] `service/LogReceiptService.java` → `addLogReceiptLine`: check the parent status allows new lines.
- [ ] Tests: add `src/test/java/lk/timbertrack/sawmill/fr24_log_receiving/` tests for every endpoint you finish (see docs/08-testing.md).

Find every place quickly: search the package for `TODO(FR-24)` and `NotImplementedYetException`.

## Folder layout

```
fr24_log_receiving/
├── api/          controllers (HTTP only) and api/dto (request and response records)
├── service/      business logic, mappers
├── domain/       JPA entities (one per table this FR owns)
└── repository/   Spring Data repositories (only services use them)
```

## Done when

- Every TODO above is ticked, and no `NotImplementedYetException` is left in this package.
- `./mvnw verify` passes, with tests for the happy path and each error case.
- The frontend screen in `src/modules/sawmill/fr-24-log-receiving` works against your endpoints.
