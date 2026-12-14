# FR-47 Wages

| | |
| --- | --- |
| Package | `src/main/java/lk/timbertrack/finance/fr47_wages` |
| Java package | `lk.timbertrack.finance.fr47_wages` |
| Frontend folder | `src/modules/finance/fr-47-wages` in timber-frontend |
| Branch | `feature/fr-47-wages` |
| Owner (week plan) | D22 |
| Permission area | `INVOICES_PAYMENTS` |

Read [docs/16-developer-guide.md](../../../../../../../docs/16-developer-guide.md) (step-by-step guide) first if this is your first FR.

## Endpoints

"Works" = already runs end to end (try it in Swagger UI). "Works + TODO checks" = runs, but the business checks marked TODO
are still yours to add. "501 TODO" = returns `501 NOT_IMPLEMENTED` until you build it.

| Method | Path | Permission | State | What it does |
| --- | --- | --- | --- | --- |
| GET | /api/v1/finance/workers | INVOICES_PAYMENTS.READ | Works | List finance.workers (paging, filters, sort, q) |
| GET | /api/v1/finance/workers/{id} | INVOICES_PAYMENTS.READ | Works | Get one row |
| POST | /api/v1/finance/workers | INVOICES_PAYMENTS.CREATE | Works + TODO checks | Create (beforeCreate hook) |
| PUT | /api/v1/finance/workers/{id} | INVOICES_PAYMENTS.UPDATE | Works + TODO checks | Partial update with version (beforeUpdate hook) |
| GET | /api/v1/finance/wages | INVOICES_PAYMENTS.READ | Works | List finance.wage_records (paging, filters, sort, q) |
| GET | /api/v1/finance/wages/{id} | INVOICES_PAYMENTS.READ | Works | Get one row |
| POST | /api/v1/finance/wages | INVOICES_PAYMENTS.CREATE | Works + TODO checks | Create (beforeCreate hook) |
| PUT | /api/v1/finance/wages/{id} | INVOICES_PAYMENTS.UPDATE | Works + TODO checks | Partial update with version (beforeUpdate hook) |
| POST | /api/v1/finance/wages/{id}/submit | INVOICES_PAYMENTS.UPDATE | Works + TODO checks | DRAFT → SUBMITTED. Submit the week for approval. |
| POST | /api/v1/finance/wages/{id}/approve | INVOICES_PAYMENTS.APPROVE | Works + TODO checks | SUBMITTED → APPROVED. Approve wages. BR-07 maker-checker. |
| POST | /api/v1/finance/wages/{id}/pay | INVOICES_PAYMENTS.APPROVE | Works + TODO checks | APPROVED → PAID. Mark paid (set paid_on). |
| GET | /api/v1/finance/wages/{id}/adjustments | INVOICES_PAYMENTS.READ | Works | List finance.wage_adjustments |
| POST | /api/v1/finance/wages/{id}/adjustments | INVOICES_PAYMENTS.UPDATE | Works + TODO checks | Add a finance.wage_adjustments row |

## Tables owned by this FR

| Table | Entity | File |
| --- | --- | --- |
| `finance.workers` | `Worker` | `domain/Worker.java` |
| `finance.wage_records` | `WageRecord` | `domain/WageRecord.java` |
| `finance.wage_adjustments` | `WageAdjustment` | `domain/WageAdjustment.java` |

The columns are in `src/main/resources/db/migration/V2026_12_14_09xx__finance_tables.sql`.
Need a new column? Add a **new** migration (docs/06-database-guide.md), then add the field to the entity, the DTOs and the mapper.

## Business rules

- **BR-07** the person who created a record cannot approve it: `businessrules/br07_maker_checker/MakerCheckerRule.java`
- **BR-10** field data must be entered within the allowed number of days: `businessrules/br10_entry_deadline/EntryDeadlineRule.java`

Call the rule class from your service. Never copy its logic.

## Your TODO list

- [ ] `service/WorkerService.java` → `beforeCreate`: check the new row against the business rules for this FR.
- [ ] `service/WorkerService.java` → `beforeUpdate`: block changes the current status does not allow.
- [ ] `service/WageRecordService.java` → `beforeCreate`: On create: BR-10 EntryDeadlineRule on week_start; compute gross / net from days_worked, overtime_hours and the worker rates.
- [ ] `service/WageRecordService.java` → `beforeUpdate`: block changes the current status does not allow.
- [ ] `service/WageRecordService.java` → `submit`: Submit the week for approval.
- [ ] `service/WageRecordService.java` → `approve`: call BR-07 before the status changes. Approve wages. BR-07 maker-checker.
- [ ] `service/WageRecordService.java` → `pay`: Mark paid (set paid_on).
- [ ] `service/WageRecordService.java` → `addWageAdjustment`: check the parent status allows new adjustments.
- [ ] Tests: add `src/test/java/lk/timbertrack/finance/fr47_wages/` tests for every endpoint you finish (see docs/08-testing.md).

Find every place quickly: search the package for `TODO(FR-47)` and `NotImplementedYetException`.

## Folder layout

```
fr47_wages/
├── api/          controllers (HTTP only) and api/dto (request and response records)
├── service/      business logic, mappers
├── domain/       JPA entities (one per table this FR owns)
└── repository/   Spring Data repositories (only services use them)
```

## Done when

- Every TODO above is ticked, and no `NotImplementedYetException` is left in this package.
- `./mvnw verify` passes, with tests for the happy path and each error case.
- The frontend screen in `src/modules/finance/fr-47-wages` works against your endpoints.
