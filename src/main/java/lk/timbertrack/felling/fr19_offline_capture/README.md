# FR-19 Offline field capture (WR-05)

| | |
| --- | --- |
| Package | `src/main/java/lk/timbertrack/felling/fr19_offline_capture` |
| Java package | `lk.timbertrack.felling.fr19_offline_capture` |
| Frontend folder | `src/modules/felling/fr-19-offline-capture` in timber-frontend |
| Branch | `feature/fr-19-offline-capture` |
| Owner (week plan) | D10 |
| Permission area | `TREES_FELLING` |

Read [docs/16-developer-guide.md](../../../../../../../docs/16-developer-guide.md) (step-by-step guide) first if this is your first FR.

## Endpoints

"Works" = already runs end to end (try it in Swagger UI). "Works + TODO checks" = runs, but the business checks marked TODO
are still yours to add. "501 TODO" = returns `501 NOT_IMPLEMENTED` until you build it.

| Method | Path | Permission | State | What it does |
| --- | --- | --- | --- | --- |
| GET | /api/v1/field-capture/entries | TREES_FELLING.READ | Works | List felling.field_sync_entries (paging, filters, sort, q) |
| GET | /api/v1/field-capture/entries/{id} | TREES_FELLING.READ | Works | Get one row |
| GET | /api/v1/field-capture/reference | TREES_FELLING.READ | Works | Everything the phone needs offline: active permits, sites, lots, approved trees, species and volume settings. |
| POST | /api/v1/field-capture/sync | TREES_FELLING.CREATE | Works | Receive a batch of offline entries. Idempotent by client_uuid: a uuid already stored returns its stored result. Apply each entry with the normal FR-16/17 services and store SYNCED / FAILED / CONFLICT / QUOTA_HOLD. |
| POST | /api/v1/field-capture/entries | TREES_FELLING.CREATE | Works | One entry from the capture page (TREE_SURVEY, FELLING_LOG or LOG_TAG). Answers SYNCED, CONFLICT or QUOTA_HOLD; idempotent by clientId. |
| POST | /api/v1/field-capture/entries/{clientId}/resolve | TREES_FELLING.UPDATE | Works | KEEP_DEVICE (audited overwrite of the log, BR-09) or KEEP_SERVER for an entry in CONFLICT. |
| POST | /api/v1/field-capture/entries/{clientId}/notify-compliance | TREES_FELLING.CREATE | Works | FR-56 felling-blocked notice for an entry held on the quota (once). |

### Entries from the capture page (`FieldCaptureService`)

- **TREE_SURVEY** creates the tree through FR-11 (it waits for FR-12 approval; a protected species is saved PROTECTED, BR-02),
  with the photo when the phone sent one (a data URL). `serverRef` is the tree's tag.
- **FELLING_LOG** needs an APPROVED tree (`data.treeId` = its tag). The first log of a tree records the felling (FR-16) on the
  lot's open work order and marks the tree FELLED. Every log is recorded against the permit quota through FR-06 (BR-01):
  over the quota the answer is QUOTA_HOLD and nothing is saved. The log is saved through FR-17 with the phone's log id.
- **LOG_TAG** puts the QR tag on a saved log.
- A log id or tag already on the server with other values is a **CONFLICT** with the server's copy; it is never overwritten
  by a sync. Unknown trees or logs, closed lots and other problems are normal API errors (the entry is stored FAILED and
  the phone tries again later).
- The answer is stored on the entry (`outcome`), so a retried send gets the same answer.
- Reference data also gives each permit's `quotaLeftM3` and each species' `nameSi` / `nameTa`.

## Tables owned by this FR

| Table | Entity | File |
| --- | --- | --- |
| `felling.field_sync_entries` | `FieldSyncEntry` | `domain/FieldSyncEntry.java` |

The columns are in `src/main/resources/db/migration/V2026_12_14_09xx__felling_tables.sql`.
Need a new column? Add a **new** migration (docs/06-database-guide.md), then add the field to the entity, the DTOs and the mapper.

## Business rules

- **BR-01** permit quota (trees and m³ per species can never pass the permit): `businessrules/br01_permit_quota/PermitQuotaRule.java`
- **BR-03** every log links back to a felled tree and its permit: `businessrules/br03_log_traceability/LogTraceabilityRule.java`
- **BR-10** field data must be entered within the allowed number of days: `businessrules/br10_entry_deadline/EntryDeadlineRule.java`

Call the rule class from your service. Never copy its logic.

## Your TODO list

- [x] `service/OfflineCaptureExtrasService.java` → `reference` (now 501): Everything the phone needs offline: active permits, sites, lots, approved trees, species and volume settings. Replace `JsonNode` with a DTO record.
- [x] `service/OfflineCaptureExtrasService.java` → `sync` (now 501): Receive a batch of offline entries. Idempotent by client_uuid: a uuid already stored returns its stored result. Apply each entry with the normal FR-16/17 services and store SYNCED / FAILED / CONFLICT / QUOTA_HOLD. Replace `JsonNode` with a DTO record.
- [x] Tests: add `src/test/java/lk/timbertrack/felling/fr19_offline_capture/` tests for every endpoint you finish (see docs/08-testing.md).

## How it works (as built)

**GET /field-capture/reference** (`OfflineReferenceResponse`, optional `?siteId=`): permits that are `ACTIVE` and in date
today, their `OPEN` lots (with site code and name), the `APPROVED` trees on those lots (`isProtected` from the tree or its
species), active species with their allowed grades, the `APPROVED` volume settings in force today, `entryDeadlineDays`
(BR-10, FR-58 setting) and the server time.

**POST /field-capture/sync** (`SyncRequest` → `SyncResponse`, in `service/OfflineSyncService.java`): up to 200 entries,
`entityType` `FELLED_TREE` (payload = the FR-16 `FelledTreeRequest`) or `LOG` (payload = the FR-17 `TimberLogRequest`;
instead of `felledTreeId` it may carry `felledTreeClientUuid`, the `clientUuid` of a `FELLED_TREE` entry).

1. A `clientUuid` that is already stored (and not `PENDING`) returns its stored result with `replayed: true`. It is never
   applied twice. A `clientUuid` that belongs to another user returns `CONFLICT` and shows nothing of the other entry.
2. A new entry is first stored as `PENDING` (the unique `client_uuid` stops two calls applying it at the same time).
3. It is applied in its own transaction through `FelledTreeService.create` / `TimberLogService.create`, so the FR-16 /
   FR-17 checks (BR-01, BR-03, BR-10) run exactly as online, and the payload is validated like the controller does.
   The felled tree keeps the phone's `clientUuid`. On success the entry becomes `SYNCED` with `result_id`.
4. Otherwise the entry stores `code: message` in `error` and becomes:

| Outcome | Status |
| --- | --- |
| BR-01 `PERMIT_QUOTA_EXCEEDED` | `QUOTA_HOLD` |
| `VERSION_CONFLICT`, `DATA_CONFLICT`, `INVALID_STATUS`, or a unique key clash (the tree was already felled) | `CONFLICT` (server data is never overwritten) |
| The log's felled tree has not arrived yet (`PARENT_NOT_SYNCED`) | `PENDING`: send the log again later, it is tried again |
| Anything else (validation, BR-10 ...) | `FAILED` |

One failing entry never stops the others. Sync entries themselves are receipts: `PUT` on them is refused (`INVALID_STATUS`).

**Depends on FR-16 and FR-17:** the quota (BR-01), traceability (BR-03) and deadline (BR-10) checks happen inside their
services, so they reach the sync as soon as those FRs are done; FR-19 does not repeat them.

Find every place quickly: search the package for `TODO(FR-19)` and `NotImplementedYetException`.

## Folder layout

```
fr19_offline_capture/
├── api/          controllers (HTTP only) and api/dto (request and response records)
├── service/      business logic, mappers
├── domain/       JPA entities (one per table this FR owns)
└── repository/   Spring Data repositories (only services use them)
```

## Done when

- Every TODO above is ticked, and no `NotImplementedYetException` is left in this package.
- `./mvnw verify` passes, with tests for the happy path and each error case.
- The frontend screen in `src/modules/felling/fr-19-offline-capture` works against your endpoints.
