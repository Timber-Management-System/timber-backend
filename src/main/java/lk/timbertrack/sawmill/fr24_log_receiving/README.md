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

This increment implements physical receiving as a separate step from inventory posting.
`CONFIRMED` means all logs on a delivered trip were physically verified at the yard, and the receipt is locked.
It is a hand-off for FR-17 and FR-29/FR-31, not evidence of posted inventory. FR-24 does not write their tables.
`COMPLETED` remains a compatible locked status; this increment does not set it.

| Method | Endpoint (prefix /api/v1/sawmill/log-receiving) | Permission | Implementation |
| --- | --- | --- | --- |
| GET | / | PRODUCTION.READ | List receipts with paging and filters |
| GET | /{id} | PRODUCTION.READ | Read a receipt |
| POST | / | PRODUCTION.CREATE | Create a pending receipt for an arrived trip and active yard |
| PUT | /{id} | PRODUCTION.UPDATE | Versioned update of an open receipt; yard change allowed before active lines |
| GET | /{id}/lines | PRODUCTION.READ | Verified, non-voided lines |
| POST | /{id}/lines | PRODUCTION.UPDATE | Verify traceability, manifest membership and calculate volume before saving |
| POST | /{id}/lines/{lineId}/void | PRODUCTION.UPDATE | Remove a verified line without deleting it; line version required, reason optional |
| POST | /{id}/confirm | PRODUCTION.UPDATE | Confirm the physical receipt; no inventory or log-stage write |

## Business rules and data

- BR-03: `TimberLogService.get` -> `FelledTreeService.get` -> `WorkOrderService.ref` -> `LogTraceabilityRule.check`.
- BR-13: `VolumeSettingService.current` -> `VolumeCalculator.volumeM3`, using FR-17 measurements in cm and metres.
- BR-09: void a line instead of deleting it. The audit records both the line and updated receipt.
- The client does not set receipt numbers, counts, status, receiver or receipt volume.
- One receipt per trip. A log can have only one active receipt line; voided lines remain in the database.
- The service calculates expected, verified and total-volume values on the server.
- `PENDING` means no active lines. `IN_PROGRESS` means lines have been added. `DRAFT` remains editable.
  `CONFIRMED` is a locked physical receipt with receiver, time and authoritative totals. The UI displays
  it as completed receiving, not as available inventory. Existing `COMPLETED` remains locked.
- Confirmation rechecks the delivered trip, yard, full manifest, traceability and registered measurements under the
  receipt lock. Discrepancy trips, incomplete receipts and physical rejections are not confirmed by this increment.
- FR-17 and inventory should consume only verified lines of confirmed receipts, then perform their own
  version-checked log transition and idempotent stock posting. FR-25 still requires the actual RECEIVED log status
  and matching available stock. The receipt alone does not make a log selectable.
- Only delivered/discrepancy trips and ACTIVE/IN_TRANSIT logs on their manifests are accepted during this increment.
- The current screen verifies registered log measurements rather than entering new measurements. An inconsistent
  registered volume, missing formula measurement or a configured scale above the database's three decimals is rejected.
- `logsRejected` is initialized to zero. Physical rejection and reconciliation handling still need a defined workflow.
  Removing an incorrectly selected log is not the same as physically rejecting it.

## Flyway

The schema alignment migration already supplies `logs_expected`, `logs_rejected` and the new receipt statuses.
The new migration `V2026_12_17_1400__fr24_receipt_integrity.sql` adds the auditable void flag/reason, a missing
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
be added again. The receipt can be confirmed after every manifest log has been verified.

## Confirm physical receipt

POST /api/v1/sawmill/log-receiving/{id}/confirm with the latest **receipt** version:

```json
{"version": 3}
```

The response status is `CONFIRMED`, with `receivedAt`, `receivedBy` and verified totals. Reconfirmation or
further editing with a new request is rejected. An exact HTTP retry uses the existing Idempotency-Key mechanism.

## Downstream hand-off

- Existing HTTP reads: GET /api/v1/sawmill/log-receiving?status=CONFIRMED and GET /{id}/lines under the same prefix.
  Lines are filtered to non-voided records. Use numeric log IDs, yardLocationId, receipt ID and line volume.
- Other backend modules can call `LogReceiptService.confirmedReceipt(receiptId)` to obtain a checked, immutable
  receipt and active lines. This method does not change inventory. Consumers must revalidate the source log and
  implement their own once-only posting protection before changing inventory. Confirming alone leaves FR-17's
  lifecycle unchanged until its owner consumes the receipt.
- No new migration is needed; existing Flyway constraints already allow CONFIRMED.

## Remaining work

- [ ] Agree on the separate FR-17 and FR-29/FR-31 hand-off contract with their owners and the admin.
- [ ] Coordinate FR-20/FR-22 discrepancy and physical rejection handling.
- [ ] Test downstream log lifecycle and inventory posting with their owners, including rollback and retry protection.
- [ ] Run full Maven verification and frontend browser tests before submitting.
