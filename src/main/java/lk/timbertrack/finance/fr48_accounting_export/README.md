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

### Core CRUD & workflow endpoints

| Method | Path | Permission | State | What it does |
| --- | --- | --- | --- | --- |
| GET | /api/v1/finance/accounting-export/config | INVOICES_PAYMENTS.READ | Works | List `finance.accounting_config` (paging, filters, sort, q) |
| GET | /api/v1/finance/accounting-export/config/{id} | INVOICES_PAYMENTS.READ | Works | Get one config row |
| POST | /api/v1/finance/accounting-export/config | INVOICES_PAYMENTS.CREATE | Works | Create config with field and period validation |
| PUT | /api/v1/finance/accounting-export/config/{id} | INVOICES_PAYMENTS.UPDATE | Works | Partial update with optimistic-lock `version` and inactive-config guard |
| GET | /api/v1/finance/accounting-export/config/{id}/mappings | INVOICES_PAYMENTS.READ | Works | List `finance.account_mappings` under one config |
| POST | /api/v1/finance/accounting-export/config/{id}/mappings | INVOICES_PAYMENTS.UPDATE | Works | Add an account mapping under an active config (format, uniqueness, formula-prefix checks) |
| GET | /api/v1/finance/accounting-export/runs | INVOICES_PAYMENTS.READ | Works | List `finance.export_runs` (paging, filters, sort, q) |
| GET | /api/v1/finance/accounting-export/runs/{id} | INVOICES_PAYMENTS.READ | Works | Get one export run |
| POST | /api/v1/finance/accounting-export/runs/{id}/approve | INVOICES_PAYMENTS.APPROVE | Works | Approve/reconcile an export run (strict BR-07 maker-checker on overlapping/`PENDING_APPROVAL` runs; Accountant self-reconciliation audited as `RECONCILE` on routine non-overlapping runs) |
| POST | /api/v1/finance/accounting-export/run | INVOICES_PAYMENTS.CREATE | Works | Build CSV/JSON export from posted data using active mappings, store bytes on `finance.export_runs`, detect overlaps, and insert run row |

### Frontend-aligned endpoints (additive)

| Method | Path | Permission | State | What it does |
| --- | --- | --- | --- | --- |
| GET | /api/v1/finance/accounting-export | INVOICES_PAYMENTS.READ | Works | Workspace payload (`config`, `mappings`, `runs`) |
| PUT | /api/v1/finance/accounting-export/connection | INVOICES_PAYMENTS.UPDATE | Works | Save validated connection & schedule settings on the active config |
| POST | /api/v1/finance/accounting-export/connection/test | INVOICES_PAYMENTS.UPDATE | Works | Validate connection configuration locally (no live third-party OAuth handshake) |
| POST | /api/v1/finance/accounting-export/mappings | INVOICES_PAYMENTS.UPDATE | Works | Create an account mapping on the active config |
| PUT | /api/v1/finance/accounting-export/mappings/{id} | INVOICES_PAYMENTS.UPDATE | Works | Edit an active mapping (inactive mappings locked with `409 INVALID_STATUS` per BR-09) |
| POST | /api/v1/finance/accounting-export/mappings/{id}/status-adjustment | INVOICES_PAYMENTS.UPDATE | Works | BR-09 deactivate/reactivate mapping with mandatory trimmed reason |
| POST | /api/v1/finance/accounting-export/runs | INVOICES_PAYMENTS.CREATE | Works | Execute export run returning `ExportRunView` (with `idempotencyKey` deduplication) |
| POST | /api/v1/finance/accounting-export/runs/{id}/retry | INVOICES_PAYMENTS.CREATE | Works | Retry a `FAILED` run with current active mappings (`rerun_of` linked) |
| GET | /api/v1/finance/accounting-export/runs/{id}/download | INVOICES_PAYMENTS.READ | Works | Download UTF-8 BOM CSV (DDE formula-neutralized) or JSON from the run's immutable snapshot |

## Tables owned by this FR

| Table | Entity | File |
| --- | --- | --- |
| `finance.accounting_config` | `AccountingConfig` | `domain/AccountingConfig.java` |
| `finance.account_mappings` | `AccountMapping` | `domain/AccountMapping.java` |
| `finance.export_runs` | `ExportRun` | `domain/ExportRun.java` |

Base columns are in `src/main/resources/db/migration/V2026_12_14_0911__finance_tables.sql`; additive FR-48 fields are in `src/main/resources/db/migration/V2026_12_21_1215__fr48_accounting_export_fields.sql`.

## Business rules & design notes

- **BR-07 (Maker-checker):** `businessrules/br07_maker_checker/MakerCheckerRule.java` is enforced on all flagged overlapping and `PENDING_APPROVAL` export runs (`403 SELF_APPROVAL_NOT_ALLOWED`, backed by `ck_export_runs_maker_checker`). Routine non-overlapping runs allow Accountant self-reconciliation recorded via `reconciled_by` and audited as `RECONCILE`.
- **BR-09 (No delete):** No `DELETE` endpoints exist (`405 DELETE_NOT_ALLOWED`). Account mappings use non-destructive `active` status adjustments with a mandatory trimmed reason, and inactive mappings cannot be edited until reactivated.
- **Posted data only:** `PostedDataQueryService` runs strictly read-only parameterized SQL against `sales.invoices` (`ISSUED`), `sales.payments` (`CLEARED`), `procurement.purchase_orders` (`APPROVED`/`COMPLETED`), and `finance.cost_entries`, never mutating source tables.
- **Export file storage:** Matching FR-55 (`V2026_12_17_1200__fr55_export_scheduled.sql`), generated CSV/JSON bytes and immutable mapping/line snapshots are stored directly on `finance.export_runs` because `admin.files` / `FileStorageService` only permits PDF and images.
- **External accounting platforms:** Live outbound OAuth/REST connectors for QuickBooks Online and Xero are out of scope (no third-party sandbox credentials provided). `POST /connection/test` validates configuration locally, and `API_SYNC` persists structured JSON payloads ready for a future external adapter.

## Your TODO list

- [x] `service/AccountingConfigService.java` → `beforeCreate`: check the new row against the business rules for this FR.
- [x] `service/AccountingConfigService.java` → `beforeUpdate`: block changes the current status does not allow.
- [x] `service/AccountingConfigService.java` → `addAccountMapping`: check the parent status allows new mappings.
- [x] `service/ExportRunService.java` → `approve`: call BR-07 before the status changes. Approve the export run before the file is released. BR-07 maker-checker.
- [x] `service/AccountingExportExtrasService.java` → `run`: build the export file for a period (`period_start`, `period_end`) using active `account_mappings`, store bytes and immutable snapshot on `finance.export_runs`, detect overlaps, and replace `JsonNode` with a typed DTO record.
- [x] Tests: added `AccountingExportServiceTest` and `AccountingExportApiTest` under `src/test/java/lk/timbertrack/finance/fr48_accounting_export/`.

## Folder layout

```
fr48_accounting_export/
├── api/          controllers (HTTP only) and api/dto (request and response records)
├── service/      business logic, mappers, posted-data queries, and CSV/JSON export builder
├── domain/       JPA entities (one per table this FR owns)
└── repository/   Spring Data repositories (only services use them)
```

## Done when

- [x] Every TODO above is ticked, and no `NotImplementedYetException` is left in this package.
- [x] `./mvnw verify` passes, with tests for the happy path and each error case.
- [x] The frontend screen in `src/modules/finance/fr-48-accounting-export` works end-to-end against these endpoints.
