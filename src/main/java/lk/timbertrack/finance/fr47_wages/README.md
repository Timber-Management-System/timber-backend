# FR-47 Wage inputs

| | |
| --- | --- |
| Package | `src/main/java/lk/timbertrack/finance/fr47_wages` |
| Java package | `lk.timbertrack.finance.fr47_wages` |
| Frontend folder | `src/modules/finance/fr-47-wages` in timber-frontend |
| Branch | `feature/fr-47-wages` |
| Owner (week plan) | D21 |
| Permission area | `INVOICES_PAYMENTS` |

Wages are entered per worker per week, approved by a second person, and summed per crew with the m³ that crew
produced, for labour cost per m³ (costing, FR-46). Wages are personal data.

```
gross = days worked × daily rate + overtime hours × overtime rate + allowances   (rounded to cents)
net   = gross − deductions, never below 0
```

## Endpoints

"Wage readers" = INVOICES_PAYMENTS CREATE or APPROVE, or the Auditor role (as the frontend's WagesPage). Reading
invoices alone (Sales, Management) is not enough.

| Method | Path | Permission | What it does |
| --- | --- | --- | --- |
| GET | /api/v1/finance/wages | wage readers | `WageData`: `workers`, `records` of the last 52 weeks, `output` (Monday → crew → m³) |
| POST | /api/v1/finance/wages | INVOICES_PAYMENTS.CREATE | Add one worker's week: `workerId` (worker code), `weekStart`, `daysWorked`, `dailyRate`, `otHours`, `otRate`, `allowances`, `deductions` |
| POST | /api/v1/finance/wages/{id}/adjustments | INVOICES_PAYMENTS.CREATE | Correct a record: the six values and a `reason` |
| POST | /api/v1/finance/wages/approve | INVOICES_PAYMENTS.APPROVE | `{ "ids": [...] }`; returns how many were approved |
| GET | /api/v1/finance/workers, /{id} | wage readers | Workers (paging, filters) |
| POST | /api/v1/finance/workers | INVOICES_PAYMENTS.CREATE | New worker: `workerCode`, `fullName`, `crew`, `site`, `dailyRate`, `overtimeRate` (crew and rates required) |
| PUT | /api/v1/finance/workers/{id} | INVOICES_PAYMENTS.UPDATE | Change a worker (with `version`); rate changes only affect new records |

## Rules

- **Week:** any date is stored as the Monday of its week. A week that has not started is `FUTURE_DATE`; one that ended
  more than 7 days ago is `ENTRY_TOO_LATE` (BR-10, `EntryDeadlineRule`). One record per worker and week (`DUPLICATE`).
  The worker must exist (404) and be active (`WRONG_STATUS`).
- **Numbers** (`INVALID_NUMBERS`, `details.problem`): no negatives (`NEGATIVE`), at most 7 days (`TOO_MANY_DAYS`) and 40
  overtime hours (`TOO_MUCH_OT`), days to 1 decimal and the rest to cents (`PRECISION`), deductions not above the gross
  (`DEDUCTIONS_TOO_HIGH`). The rates are copied into the record, so later rate changes don't alter history.
- **Approval (BR-07):** the approver did not enter the record or make its last correction. In a batch such records are
  skipped; a single one is `SELF_APPROVAL` (403).
- **Corrections (BR-09):** nothing is edited in place or deleted. An adjustment needs a reason of 10+ characters
  (`REASON_REQUIRED`) and stores each changed value (`changes`: field, from, to) and the change in gross; the record goes
  back to SUBMITTED for approval. Paid records can't be corrected.

## Crew output (labour cost per m³)

`output` sums, per week (Monday, company time) and crew: **FELLING** trees felled (`felling.felled_trees`, not voided),
**TRANSPORT** m³ loaded on trips that were not cancelled, **SAWMILL** production output that is saved or posted, **YARD**
posted stock movements. Read-only SQL on those tables.

## Tables

`V2026_12_17_0900__fr47_wages.sql`: `finance.workers` gets `crew` and `site`; `finance.wage_records` gets `daily_rate`,
`overtime_rate`, `allowances`, `approved_at` and checks (Monday, 0–7 days, 0–40 overtime hours, amounts ≥ 0);
`finance.wage_adjustments` gets `changes` (jsonb) and a reason of 10+ characters.

Tests: `src/test/java/lk/timbertrack/finance/fr47_wages/WagesIntegrationTest.java`.
