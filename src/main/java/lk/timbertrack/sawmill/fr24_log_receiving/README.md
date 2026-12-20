# FR-24 Log receiving

| | |
| --- | --- |
| Package | `src/main/java/lk/timbertrack/sawmill/fr24_log_receiving` |
| Java package | `lk.timbertrack.sawmill.fr24_log_receiving` |
| Frontend folder | `src/modules/sawmill/fr-24-log-receiving` in timber-frontend |
| Branch | `feature/fr-24-log-receiving` |
| Owner (week plan) | D13 |
| Permission area | `PRODUCTION` |

Read [docs/16-developer-guide.md](../../../../../../../docs/16-developer-guide.md) before developing.

## Implementation status

This increment implements open receipts only. Confirmation intentionally returns 501 until the inventory
and log-status write contracts are available. Do not treat an open receipt as stock.

| Method | Endpoint (prefix /api/v1/sawmill/log-receiving) | Permission | Implementation |
| --- | --- | --- | --- |
| GET | / | PRODUCTION.READ | List receipts with paging and filters |
| GET | /{id} | PRODUCTION.READ | Read a receipt |
| POST | / | PRODUCTION.CREATE | Create a pending receipt for an arrived trip and active yard |
| PUT | /{id} | PRODUCTION.UPDATE | Versioned update of an open receipt; yard change allowed before active lines |
| GET | /{id}/lines | PRODUCTION.READ | Verified, non-voided lines |
| POST | /{id}/lines | PRODUCTION.UPDATE | Verify traceability, manifest membership and calculate volume before saving |
| POST | /{id}/lines/{lineId}/void | PRODUCTION.UPDATE | Remove a verified line without deleting it; line version required, reason optional |
| POST | /{id}/confirm | PRODUCTION.UPDATE | 501 pending the final receiving/stock transaction |

## Business rules and data

- BR-03: `TimberLogService.get` -> `FelledTreeService.get` -> `WorkOrderService.ref` -> `LogTraceabilityRule.check`.
- BR-13: `VolumeSettingService.current` -> `VolumeCalculator.volumeM3`, using FR-17 measurements in cm and metres.
- BR-09: void a line instead of deleting it. The audit records both the line and updated receipt.
- The client does not set receipt numbers, counts, status, receiver or receipt volume.
- One receipt per trip. A log can have only one active receipt line; voided lines remain in the database.
- The service calculates expected, verified and total-volume values on the server.
- `PENDING` means the receipt has no active lines. `IN_PROGRESS` means lines have been added. Final `COMPLETED`
  will mean all required stock and traceability updates committed. Existing `DRAFT` remains editable and
  existing `CONFIRMED` remains locked for compatibility.
- Only delivered/discrepancy trips and ACTIVE/IN_TRANSIT logs on their manifests are accepted during this increment.
- The current screen verifies registered log measurements rather than entering new measurements. An inconsistent
  registered volume, missing formula measurement or a configured scale above the database's three decimals is rejected.
- `logsRejected` is initialized to zero. Physical rejection and reconciliation handling still need a defined workflow.
  Removing an incorrectly selected log is not the same as physically rejecting it.

## Flyway

The schema alignment migration already supplies `logs_expected`, `logs_rejected` and the new receipt statuses.
The new migration `V2026_12_17_1024__fr24_receipt_integrity.sql` adds the auditable void flag/reason, a missing
log foreign key and unique indexes. It only changes FR-24-owned tables. Do not edit existing migrations.
If existing receipts contain conflicting trips or invalid log references, review the data with the admin;
do not delete it to force the migration to pass. Check that the migration version is unused and newer than
all merged migrations before starting Flyway for the first time.

## Local validation (Windows)

From the backend repository root, with Docker Desktop running:

```powershell
docker compose -f compose.dev.yml up -d
.\mvnw.cmd "-Dtest=ReceiptVolumeTest,LogReceiptServiceTest" test
.\mvnw.cmd "-Dtest=LogReceiptApiTest" test
.\mvnw.cmd verify
```

The API test prepares isolated fixtures inside the team's embedded test PostgreSQL. Do not run its fixture SQL
against shared or production data. Tests require the full backend repository and its existing test dependencies.

## Example Swagger requests

Use actual numeric database IDs obtained from an arrived delivery and an active yard. The example values are
placeholders, not seed IDs. Authenticate as a user with PRODUCTION permissions and use the project's CSRF and
Idempotency-Key conventions.

Create receipt, POST /api/v1/sawmill/log-receiving:

```json
{
  "tripId": 20,
  "yardLocationId": 30
}
```

Add a verified line, POST /api/v1/sawmill/log-receiving/{id}/lines:

```json
{
  "logId": 10
}
```

Read the receipt to get the latest parent version and list the lines to get each line ID and version.

Remove an incorrectly selected log, POST /api/v1/sawmill/log-receiving/{id}/lines/{lineId}/void:

```json
{
  "version": 0,
  "reason": "Incorrect log selection"
}
```

The reason is optional and blank values are stored as NULL. Use the actual line version rather than assuming it is zero.
The original row remains auditable, and the log can
be added again. Confirmation remains disabled at this stage.

## Remaining work

- [ ] Coordinate FR-17's version-checked RECEIVED transition.
- [ ] Coordinate FR-29/FR-31's receipt posting, including creation/lookup of the stock item and its balance update in the same transaction.
- [ ] Coordinate FR-20/FR-22's received-log/reconciliation ownership and physical rejection handling.
- [ ] Complete and test the confirmation transaction, including rollback and retry protection.
- [ ] Complete the frontend lookup and real API integration, with status and version mapping.
- [ ] Run the full Maven verification and review any remaining test cases before opening the final PR.

Tests and this increment are intended for review on the feature branch, not a finished FR-24 release.
