# FR-54 Traceability and audit

| | |
| --- | --- |
| Package | `src/main/java/lk/timbertrack/reporting/fr54_traceability_audit` |
| Java package | `lk.timbertrack.reporting.fr54_traceability_audit` |
| Frontend folder | `src/modules/reports/fr-54-traceability-audit` in timber-frontend |
| Branch | `feature/fr-54-traceability-audit` |
| Owner (week plan) | D10 |
| Permission area | `REPORTS` |

## Endpoints

| Method | Path | Permission | What it does |
| --- | --- | --- | --- |
| GET | /api/v1/reports/traceability | REPORTS.READ | Trace graph and permit-to-sale reconciliation. `format=json` (default), `csv`, `pdf` or `xlsx`. |
| GET | /api/v1/reports/traceability/shared-links | REPORTS.READ + sharer | Shares of the record, newest first. |
| POST | /api/v1/reports/traceability/shared-links | REPORTS.READ + sharer | Share read-only with a regulator or external auditor (S-19.9). 201. |
| POST | /api/v1/reports/traceability/shared-links/{id}/revoke | REPORTS.READ + sharer | Revoke a share now. |

"Sharer": LICENCES_PERMITS or CUSTOMERS_SALES APPROVE, and not the Auditor (the frontend's `canShare`). Others get 403.

### The trace graph (the frontend's TraceabilityData)

`nodes` are PERMIT → TREE → LOG → PRODUCTION → BATCH → INVOICE → CUSTOMER. Each node lists its `parents`:

| Kind | Source | id | Parents | Figures |
| --- | --- | --- | --- | --- |
| PERMIT | approved felling permits (FR-05) | permit number | none | `m3`: m³ quota (or the sum of the species quotas) |
| TREE | felled trees not voided (FR-16) | tree tag, else `TREE-<id>` | the permit (tree's, else its work order's) | |
| LOG | log tags not voided (FR-17) | log number | the tree | `m3`: log volume. `loadedM3`: on the last trip (FR-20), else the log volume. `receivedM3`: on a confirmed receipt (FR-24); a log that is RECEIVED, PROCESSED or issued to an order without a receipt line counts as received as loaded. Absent = not received yet. |
| PRODUCTION | processing orders with inputs, not cancelled (FR-25) | order number | the logs issued | |
| BATCH | saved or posted output (FR-26) | batch number | the order | `m3`: output volume |
| INVOICE | issued invoices (FR-39) whose dispatch (FR-38) carried a batch's stock item | invoice number | the batches | |
| CUSTOMER | the invoice's customer | customer code | the invoices | `label`: name |

If two records have the same number, the second gets its kind in front, for example `TREE:T-12`.

`tolerancePercent` is the BR-11 transport tolerance (FR-58 transport settings, default 2).

### Reconciliation (`rows`, the same as the frontend's `reconcile()`)

Per permit, over every record below it:
- felled, received and in-transit m³;
- the loaded-vs-received difference (BR-11);
- sawn input, output, sold and in-yard m³. An order that mixed logs from two permits is split by its input.

The status is checked in this order:
- OVER_QUOTA: felled > quota.
- INVESTIGATION: the transport difference is beyond the tolerance.
- IN_TRANSIT: some logs are not received yet.
- RECONCILED: none of the above.

CSV, PDF and XLSX (`traceability-audit-<date>`) carry the reconciliation, and the logs that do not lead back to a tree and a
permit (BR-03). `service/TraceabilityRenderer.java` lets FR-55 schedule it as `traceability-audit` (a snapshot).

### Shares (table `reporting.trace_shares`, migration `V2026_12_17_1100`)

- `recipient` and a valid `email`, else 422 `INVALID_RECIPIENT`.
- `expiresOn` after today and at most 30 days ahead, else 422 `INVALID_EXPIRY`.
- `scope` is `ALL` or an approved felling permit number (any case), else 422 `INVALID_SCOPE`.
- Revoking twice: 409 `ALREADY_REVOKED`. An unknown id: 404.
- Sharing (`SHARE`) and revoking (`REVOKE`) are audited. Shares are never deleted (BR-09).
- The recipient signs in with an Auditor account. This table is the record of who was given access, to what and until when.

## Tests

`src/test/java/lk/timbertrack/reporting/fr54_traceability_audit/TraceabilityAuditIntegrationTest.java`:
- a permit-to-customer chain, with a log in transit and a log that breaks BR-03: the graph, the reconciliation (IN_TRANSIT, then OVER_QUOTA), CSV, PDF and XLSX;
- sharing, each validation error, revoking twice, an unknown share, the audit rows, and the Auditor and Sales roles refused.
