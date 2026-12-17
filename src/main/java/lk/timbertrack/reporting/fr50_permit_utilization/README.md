# FR-50 Permit utilisation report

| | |
| --- | --- |
| Package | `src/main/java/lk/timbertrack/reporting/fr50_permit_utilization` |
| Java package | `lk.timbertrack.reporting.fr50_permit_utilization` |
| Frontend folder | `src/modules/reports/fr-50-permit-utilization` in timber-frontend |
| Branch | `feature/fr-50-permit-utilization` |
| Owner (week plan) | D04 |
| Permission area | `REPORTS` |

## Endpoints

| Method | Path | Permission | What it does |
| --- | --- | --- | --- |
| GET | /api/v1/reports/permit-utilization | REPORTS.READ | Quota allowed vs used per permit, the outlook to expiry and the documents that expire. `format=json` (default), `csv`, `pdf` or `xlsx`. |

### JSON (the frontend's PermitReportData)

| Field | What it is |
| --- | --- |
| `asOf` | Today in the company time zone. |
| `permits` | Every approved felling permit (ACTIVE, SUSPENDED, EXPIRED), the same records as FR-06 `GET /licence-permit/quota/permits`. |
| `entries` | Every felling entry, APPROVED and BLOCKED, the same as FR-06 `GET /licence-permit/quota/felling-entries`. |
| `documents` | Licences and permits the expiry alerts watch, the same as FR-07 `GET /licence-permit/expiry/documents`. |
| `rows` | The server's forecast per permit, the figures the CSV and PDF carry (below). |

The report calls the FR-06 and FR-07 services, never their tables or repositories, so it always agrees with those screens.

### The forecast (`service/PermitOutlook.java`, the same as the frontend's `utils/utilization.ts`)

- Rate: m³ used since the permit became valid ÷ days since then (at least 1), to 3 decimals.
- Projected: used + rate × days left, never more than allocated. Projected unused: allocated − projected.
- Outlook, checked in this order:
  - CLOSED: the permit is not ACTIVE or is past its last day. Projected unused is then what is left.
  - USED_UP: nothing left.
  - RUNS_OUT_FIRST: at this rate the quota runs out before the last day. `runsOutOn` is today + ⌈left ÷ rate⌉, and `daysEarly` is the days between that and the last day.
  - UNDERUSED: more than 20% of the quota would be left unused.
  - ON_TRACK: none of the above.
- Rows are sorted RUNS_OUT_FIRST, USED_UP, UNDERUSED, ON_TRACK, CLOSED, then by used % (highest first).
- `blockedAttempts` counts the BLOCKED entries (FR-06.4); `lastFelling` is the latest approved felling date.

### CSV, PDF and XLSX

Two tables: permit utilisation, and the ACTIVE licences and permits that expire within 90 days.
- CSV is UTF-8 with a BOM, with cells that start with = + - @ escaped (SEC-16).
- PDF is A4 landscape, with the company name and the time generated (Asia/Colombo).
- XLSX has one sheet per table, with numbers as numbers.
- The file is named `permit-utilisation-<date>.csv|pdf|xlsx`.
- `format=xml` or any other value returns 400 `VALIDATION_FAILED`.

The format switch and the CSV, PDF and XLSX writers are shared by the reports in `reporting/common/service/ReportExport.java`.
`service/PermitUtilizationRenderer.java` lets FR-55 schedule this report as `permit-utilization` (a snapshot).

## Tables owned by this FR

None. It is read-only.

## Tests

`src/test/java/lk/timbertrack/reporting/fr50_permit_utilization/PermitUtilizationIntegrationTest.java`:
- a permit that runs out first and one that is underused, with their figures, the blocked attempt and the expiring licence, in JSON, CSV, PDF and XLSX;
- an unknown format, and a user without REPORTS.
