# FR-06 Quota tracking

| | |
| --- | --- |
| Package | `src/main/java/lk/timbertrack/licence/fr06_quota_tracking` |
| Java package | `lk.timbertrack.licence.fr06_quota_tracking` |
| Frontend folder | `src/modules/licence-permit/fr-06-quota-tracking` in timber-frontend |
| Branch | `feature/fr-06-quota-tracking` |
| Owner (week plan) | D04 |
| Permission area | `LICENCES_PERMITS` |

Read [docs/16-developer-guide.md](../../../../../../../docs/16-developer-guide.md) (step-by-step guide) first if this is your first FR.

## Endpoints

"Works" = already runs end to end (try it in Swagger UI). "Works + TODO checks" = runs, but the business checks marked TODO
are still yours to add. "501 TODO" = returns `501 NOT_IMPLEMENTED` until you build it.

| Method | Path | Permission | State | What it does |
| --- | --- | --- | --- | --- |
| GET | /api/v1/licence-permit/quota | LICENCES_PERMITS.READ | Works | List licence.permit_species_quotas (paging, filters, sort, q) |
| GET | /api/v1/licence-permit/quota/{id} | LICENCES_PERMITS.READ | Works | Get one row |
| GET | /api/v1/licence-permit/quota/entries | LICENCES_PERMITS.READ | Works | List licence.felling_entries (paging, filters, sort, q) |
| GET | /api/v1/licence-permit/quota/entries/{id} | LICENCES_PERMITS.READ | Works | Get one row |
| POST | /api/v1/licence-permit/quota/entries | LICENCES_PERMITS.CREATE | Works + TODO checks | Create (beforeCreate hook) |
| GET | /api/v1/licence-permit/quota/summary | LICENCES_PERMITS.READ | 501 TODO | Quota used vs. allowed per permit and species, for the quota dashboard. |

## Tables owned by this FR

| Table | Entity | File |
| --- | --- | --- |
| `licence.felling_entries` | `FellingEntry` | `domain/FellingEntry.java` |

The columns are in `src/main/resources/db/migration/V2026_12_14_09xx__licence_tables.sql`.
Need a new column? Add a **new** migration (docs/06-database-guide.md), then add the field to the entity, the DTOs and the mapper.

## Business rules

- **BR-01** permit quota (trees and m³ per species can never pass the permit): `businessrules/br01_permit_quota/PermitQuotaRule.java`
- **BR-02** protected species need an approval reference before felling: `businessrules/br02_protected_species/ProtectedSpeciesRule.java`

Call the rule class from your service. Never copy its logic.

## Your TODO list

- [ ] `service/FellingEntryService.java` → `beforeCreate`: Before saving: BR-01 PermitQuotaRule (add this entry to used_trees / used_m3 of the matching permit_species_quotas row and fail if it goes over), BR-02 ProtectedSpeciesRule.
- [ ] `service/QuotaTrackingExtrasService.java` → `summary` (now 501): Quota used vs. allowed per permit and species, for the quota dashboard. Replace `JsonNode` with a DTO record.
- [ ] Tests: add `src/test/java/lk/timbertrack/licence/fr06_quota_tracking/` tests for every endpoint you finish (see docs/08-testing.md).

Find every place quickly: search the package for `TODO(FR-06)` and `NotImplementedYetException`.

## Folder layout

```
fr06_quota_tracking/
├── api/          controllers (HTTP only) and api/dto (request and response records)
├── service/      business logic, mappers
├── domain/       JPA entities (one per table this FR owns)
└── repository/   Spring Data repositories (only services use them)
```

## Done when

- Every TODO above is ticked, and no `NotImplementedYetException` is left in this package.
- `./mvnw verify` passes, with tests for the happy path and each error case.
- The frontend screen in `src/modules/licence-permit/fr-06-quota-tracking` works against your endpoints.
