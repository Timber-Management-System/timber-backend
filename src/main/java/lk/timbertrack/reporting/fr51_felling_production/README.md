# FR-51 Felling and production report

| | |
| --- | --- |
| Package | `src/main/java/lk/timbertrack/reporting/fr51_felling_production` |
| Java package | `lk.timbertrack.reporting.fr51_felling_production` |
| Frontend folder | `src/modules/reports/fr-51-felling-production` in timber-frontend |
| Branch | `feature/fr-51-felling-production` |
| Owner (week plan) | D08 |
| Permission area | `REPORTS` |

## Endpoints

| Method | Path | Permission | What it does |
| --- | --- | --- | --- |
| GET | /api/v1/reports/felling-production | REPORTS.READ | Trees felled, logs and m³; sawmill input, output, yield and wastage. `from`, `to` (yyyy-MM-dd, default the last two years), `format=json` (default), `csv`, `pdf` or `xlsx`. |

### JSON (the frontend's FellingProductionData)

| Field | What it is |
| --- | --- |
| `felling` | Felled trees (FR-16) that are not VOIDED, grouped by day, site, permit and species. `logs` counts the tree's log tags (FR-17) that are not voided, or the tree's `log_count` when it is higher. Site is the work order's site, else the permit's. |
| `runs` | One per processing order (FR-25) with SAVED or POSTED output (FR-26). `inputM3` is the logs issued to it, `outputM3` the output (`total_m3`, else the sum of its lines), `date` the latest output date. |
| `runs[].wastage` | Wastage by SAWDUST, SLABS, TRIMMINGS and DEFECTS. The free-text type is mapped: sawdust…, slab…, trim… or offcut…; anything else is DEFECTS. |
| `runs[].byProductM3` | Wastage whose disposal is SOLD, REUSED, FIREWOOD or FUEL. |
| `settings` | `method` and `barkBasis` in force (FR-57 volume settings, BR-13, BR-15); every volume is reported on that basis. `yieldTargetPct` and `yieldLowPct` come from the `production` settings section, default 50 and 42. |

The page applies BR-14 and BR-15 itself and leaves a run with output above input out of the yield figures.

### CSV, PDF and XLSX

Two tables: felling by day, site, permit and species; production runs with yield %, wastage, by-product and a BR-14 check.
- The file is named `felling-production-<date>.csv|pdf|xlsx` (XLSX: one sheet per table).
- A bad date, `from` after `to`, or an unknown format returns 400 `VALIDATION_FAILED`.

The format switch and the file layout are shared with the other reports in `reporting/common/service/ReportExport.java`.
`service/FellingProductionRenderer.java` lets FR-55 schedule this report as `felling-production` for a period.

## Tables owned by this FR

None. It is read-only SQL over felling.felled_trees, felling.logs, felling.work_orders, sawmill.processing_orders,
sawmill.processing_inputs, sawmill.production_outputs, sawmill.production_output_lines and sawmill.production_wastage.

## Tests

`src/test/java/lk/timbertrack/reporting/fr51_felling_production/FellingProductionIntegrationTest.java`:
- felling and a production run (with a voided tree and a draft output left out), wastage mapping and by-product, the date filter, CSV, PDF and XLSX;
- bad dates, and a user without REPORTS.
