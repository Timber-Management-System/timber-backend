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
| GET | /api/v1/field-capture/reference | TREES_FELLING.READ | 501 TODO | Everything the phone needs offline: active permits, sites, lots, approved trees, species and volume settings. |
| POST | /api/v1/field-capture/sync | TREES_FELLING.CREATE | 501 TODO | Receive a batch of offline entries. Idempotent by client_uuid: a uuid already stored returns its stored result. Apply each entry with the normal FR-16/17 services and store SYNCED / FAILED / CONFLICT / QUOTA_HOLD. |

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

- [ ] `service/OfflineCaptureExtrasService.java` → `reference` (now 501): Everything the phone needs offline: active permits, sites, lots, approved trees, species and volume settings. Replace `JsonNode` with a DTO record.
- [ ] `service/OfflineCaptureExtrasService.java` → `sync` (now 501): Receive a batch of offline entries. Idempotent by client_uuid: a uuid already stored returns its stored result. Apply each entry with the normal FR-16/17 services and store SYNCED / FAILED / CONFLICT / QUOTA_HOLD. Replace `JsonNode` with a DTO record.
- [ ] Tests: add `src/test/java/lk/timbertrack/felling/fr19_offline_capture/` tests for every endpoint you finish (see docs/08-testing.md).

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
