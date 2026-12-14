# FR-16 Felled trees

| | |
| --- | --- |
| Package | `src/main/java/lk/timbertrack/felling/fr16_felled_trees` |
| Java package | `lk.timbertrack.felling.fr16_felled_trees` |
| Frontend folder | `src/modules/felling/fr-16-felled-trees` in timber-frontend |
| Branch | `feature/fr-16-felled-trees` |
| Owner (week plan) | D08 |
| Permission area | `TREES_FELLING` |

Read [docs/16-developer-guide.md](../../../../../../../docs/16-developer-guide.md) (step-by-step guide) first if this is your first FR.

## Endpoints

"Works" = already runs end to end (try it in Swagger UI). "Works + TODO checks" = runs, but the business checks marked TODO
are still yours to add. "501 TODO" = returns `501 NOT_IMPLEMENTED` until you build it.

| Method | Path | Permission | State | What it does |
| --- | --- | --- | --- | --- |
| GET | /api/v1/felling/felled-trees | TREES_FELLING.READ | Works | List felling.felled_trees (paging, filters, sort, q) |
| GET | /api/v1/felling/felled-trees/{id} | TREES_FELLING.READ | Works | Get one row |
| POST | /api/v1/felling/felled-trees | TREES_FELLING.CREATE | Works + TODO checks | Create (beforeCreate hook) |
| PUT | /api/v1/felling/felled-trees/{id} | TREES_FELLING.UPDATE | Works + TODO checks | Partial update with version (beforeUpdate hook) |

## Tables owned by this FR

| Table | Entity | File |
| --- | --- | --- |
| `felling.felled_trees` | `FelledTree` | `domain/FelledTree.java` |

The columns are in `src/main/resources/db/migration/V2026_12_14_09xx__felling_tables.sql`.
Need a new column? Add a **new** migration (docs/06-database-guide.md), then add the field to the entity, the DTOs and the mapper.

## Business rules

- **BR-01** permit quota (trees and m³ per species can never pass the permit): `businessrules/br01_permit_quota/PermitQuotaRule.java`
- **BR-03** every log links back to a felled tree and its permit: `businessrules/br03_log_traceability/LogTraceabilityRule.java`
- **BR-10** field data must be entered within the allowed number of days: `businessrules/br10_entry_deadline/EntryDeadlineRule.java`

Call the rule class from your service. Never copy its logic.

## Your TODO list

- [ ] `service/FelledTreeService.java` → `beforeCreate`: On create: BR-10 EntryDeadlineRule on felled_on; BR-01 add the volume to the permit quota (FR-06 service); mark the site.trees row FELLED.
- [ ] `service/FelledTreeService.java` → `beforeUpdate`: block changes the current status does not allow.
- [ ] Tests: add `src/test/java/lk/timbertrack/felling/fr16_felled_trees/` tests for every endpoint you finish (see docs/08-testing.md).

Find every place quickly: search the package for `TODO(FR-16)` and `NotImplementedYetException`.

## Folder layout

```
fr16_felled_trees/
├── api/          controllers (HTTP only) and api/dto (request and response records)
├── service/      business logic, mappers
├── domain/       JPA entities (one per table this FR owns)
└── repository/   Spring Data repositories (only services use them)
```

## Done when

- Every TODO above is ticked, and no `NotImplementedYetException` is left in this package.
- `./mvnw verify` passes, with tests for the happy path and each error case.
- The frontend screen in `src/modules/felling/fr-16-felled-trees` works against your endpoints.
