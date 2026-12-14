# FR-48 Accounting export

| | |
| --- | --- |
| Package | `src/main/java/lk/timbertrack/finance/fr48_accounting_export` |
| Java package | `lk.timbertrack.finance.fr48_accounting_export` |
| Frontend folder | `src/modules/finance/fr-48-accounting-export` in timber-frontend |
| Branch | `feature/fr-48-accounting-export` |
| Owner (week plan) | D22 |
| Permission area | `INVOICES_PAYMENTS` |

Read [docs/16-developer-guide.md](../../../../../../../docs/16-developer-guide.md) (step-by-step guide) first if this is your first FR.

## Endpoints

"Works" = already runs end to end (try it in Swagger UI). "Works + TODO checks" = runs, but the business checks marked TODO
are still yours to add. "501 TODO" = returns `501 NOT_IMPLEMENTED` until you build it.

| Method | Path | Permission | State | What it does |
| --- | --- | --- | --- | --- |
| GET | /api/v1/finance/accounting-export/config | INVOICES_PAYMENTS.READ | Works | List finance.accounting_config (paging, filters, sort, q) |
| GET | /api/v1/finance/accounting-export/config/{id} | INVOICES_PAYMENTS.READ | Works | Get one row |
| POST | /api/v1/finance/accounting-export/config | INVOICES_PAYMENTS.CREATE | Works + TODO checks | Create (beforeCreate hook) |
| PUT | /api/v1/finance/accounting-export/config/{id} | INVOICES_PAYMENTS.UPDATE | Works + TODO checks | Partial update with version (beforeUpdate hook) |
| GET | /api/v1/finance/accounting-export/config/{id}/mappings | INVOICES_PAYMENTS.READ | Works | List finance.account_mappings |
| POST | /api/v1/finance/accounting-export/config/{id}/mappings | INVOICES_PAYMENTS.UPDATE | Works + TODO checks | Add a finance.account_mappings row |
| GET | /api/v1/finance/accounting-export/runs | INVOICES_PAYMENTS.READ | Works | List finance.export_runs (paging, filters, sort, q) |
| GET | /api/v1/finance/accounting-export/runs/{id} | INVOICES_PAYMENTS.READ | Works | Get one row |
| POST | /api/v1/finance/accounting-export/runs/{id}/approve | INVOICES_PAYMENTS.APPROVE | Works + TODO checks | PENDING_APPROVAL → APPROVED. Approve the export run before the file is released. BR-07 maker-checker. |
| POST | /api/v1/finance/accounting-export/run | INVOICES_PAYMENTS.CREATE | 501 TODO | Build the export file for a period (period_start, period_end) using account_mappings; store it with FileStorage; insert an export_runs row. |

## Tables owned by this FR

| Table | Entity | File |
| --- | --- | --- |
| `finance.accounting_config` | `AccountingConfig` | `domain/AccountingConfig.java` |
| `finance.account_mappings` | `AccountMapping` | `domain/AccountMapping.java` |
| `finance.export_runs` | `ExportRun` | `domain/ExportRun.java` |

The columns are in `src/main/resources/db/migration/V2026_12_14_09xx__finance_tables.sql`.
Need a new column? Add a **new** migration (docs/06-database-guide.md), then add the field to the entity, the DTOs and the mapper.

## Business rules

- **BR-07** the person who created a record cannot approve it: `businessrules/br07_maker_checker/MakerCheckerRule.java`

Call the rule class from your service. Never copy its logic.

## Your TODO list

- [ ] `service/AccountingConfigService.java` → `beforeCreate`: check the new row against the business rules for this FR.
- [ ] `service/AccountingConfigService.java` → `beforeUpdate`: block changes the current status does not allow.
- [ ] `service/AccountingConfigService.java` → `addAccountMapping`: check the parent status allows new mappings.
- [ ] `service/ExportRunService.java` → `approve`: call BR-07 before the status changes. Approve the export run before the file is released. BR-07 maker-checker.
- [ ] `service/AccountingExportExtrasService.java` → `run` (now 501): Build the export file for a period (period_start, period_end) using account_mappings; store it with FileStorage; insert an export_runs row. Replace `JsonNode` with a DTO record.
- [ ] Tests: add `src/test/java/lk/timbertrack/finance/fr48_accounting_export/` tests for every endpoint you finish (see docs/08-testing.md).

Find every place quickly: search the package for `TODO(FR-48)` and `NotImplementedYetException`.

## Folder layout

```
fr48_accounting_export/
├── api/          controllers (HTTP only) and api/dto (request and response records)
├── service/      business logic, mappers
├── domain/       JPA entities (one per table this FR owns)
└── repository/   Spring Data repositories (only services use them)
```

## Done when

- Every TODO above is ticked, and no `NotImplementedYetException` is left in this package.
- `./mvnw verify` passes, with tests for the happy path and each error case.
- The frontend screen in `src/modules/finance/fr-48-accounting-export` works against your endpoints.
