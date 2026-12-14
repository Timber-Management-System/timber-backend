# FR-13 Protected species

| | |
| --- | --- |
| Package | `src/main/java/lk/timbertrack/site/fr13_protected_species` |
| Java package | `lk.timbertrack.site.fr13_protected_species` |
| Frontend folder | `src/modules/site-tree/fr-13-protected-species` in timber-frontend |
| Branch | `feature/fr-13-protected-species` |
| Owner (week plan) | D07 |
| Permission area | `TREES_FELLING` |

Read [docs/16-developer-guide.md](../../../../../../../docs/16-developer-guide.md) (step-by-step guide) first if this is your first FR.

## Endpoints

"Works" = already runs end to end (try it in Swagger UI). "Works + TODO checks" = runs, but the business checks marked TODO
are still yours to add. "501 TODO" = returns `501 NOT_IMPLEMENTED` until you build it.

| Method | Path | Permission | State | What it does |
| --- | --- | --- | --- | --- |
| GET | /api/v1/site-tree/protected-species | TREES_FELLING.READ | Works | List site.protected_species (paging, filters, sort, q) |
| GET | /api/v1/site-tree/protected-species/{id} | TREES_FELLING.READ | Works | Get one row |
| POST | /api/v1/site-tree/protected-species | TREES_FELLING.CREATE | Works + TODO checks | Create (beforeCreate hook) |
| PUT | /api/v1/site-tree/protected-species/{id} | TREES_FELLING.UPDATE | Works + TODO checks | Partial update with version (beforeUpdate hook) |
| GET | /api/v1/site-tree/protected-species/{id}/events | TREES_FELLING.READ | Works | List site.protected_species_events |
| POST | /api/v1/site-tree/protected-species/{id}/events | TREES_FELLING.UPDATE | Works + TODO checks | Add a site.protected_species_events row |

## Tables owned by this FR

| Table | Entity | File |
| --- | --- | --- |
| `site.protected_species` | `ProtectedSpecies` | `domain/ProtectedSpecies.java` |
| `site.protected_species_events` | `ProtectedSpeciesEvent` | `domain/ProtectedSpeciesEvent.java` |

The columns are in `src/main/resources/db/migration/V2026_12_14_09xx__site_tables.sql`.
Need a new column? Add a **new** migration (docs/06-database-guide.md), then add the field to the entity, the DTOs and the mapper.

## Business rules

- **BR-02** protected species need an approval reference before felling: `businessrules/br02_protected_species/ProtectedSpeciesRule.java`

Call the rule class from your service. Never copy its logic.

## Your TODO list

- [ ] `service/ProtectedSpeciesService.java` → `beforeCreate`: check the new row against the business rules for this FR.
- [ ] `service/ProtectedSpeciesService.java` → `beforeUpdate`: block changes the current status does not allow.
- [ ] `service/ProtectedSpeciesService.java` → `addProtectedSpeciesEvent`: check the parent status allows new events.
- [ ] Tests: add `src/test/java/lk/timbertrack/site/fr13_protected_species/` tests for every endpoint you finish (see docs/08-testing.md).

Find every place quickly: search the package for `TODO(FR-13)` and `NotImplementedYetException`.

## Folder layout

```
fr13_protected_species/
├── api/          controllers (HTTP only) and api/dto (request and response records)
├── service/      business logic, mappers
├── domain/       JPA entities (one per table this FR owns)
└── repository/   Spring Data repositories (only services use them)
```

## Done when

- Every TODO above is ticked, and no `NotImplementedYetException` is left in this package.
- `./mvnw verify` passes, with tests for the happy path and each error case.
- The frontend screen in `src/modules/site-tree/fr-13-protected-species` works against your endpoints.
