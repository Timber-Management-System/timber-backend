# FR-11 Tree survey

| | |
| --- | --- |
| Package | `src/main/java/lk/timbertrack/site/fr11_tree_survey` |
| Java package | `lk.timbertrack.site.fr11_tree_survey` |
| Frontend folder | `src/modules/site-tree/fr-11-tree-survey` in timber-frontend |
| Branch | `feature/fr-11-tree-survey` |
| Owner (week plan) | D06 |
| Permission area | `TREES_FELLING` |

Read [docs/16-developer-guide.md](../../../../../../../docs/16-developer-guide.md) (step-by-step guide) first if this is your first FR.

## Endpoints

"Works" = already runs end to end (try it in Swagger UI). "Works + TODO checks" = runs, but the business checks marked TODO
are still yours to add. "501 TODO" = returns `501 NOT_IMPLEMENTED` until you build it.

| Method | Path | Permission | State | What it does |
| --- | --- | --- | --- | --- |
| GET | /api/v1/site-tree/trees | TREES_FELLING.READ | Works | List site.trees (paging, filters, sort, q) |
| GET | /api/v1/site-tree/trees/{id} | TREES_FELLING.READ | Works | Get one row |
| POST | /api/v1/site-tree/trees | TREES_FELLING.CREATE | Works + TODO checks | Create (beforeCreate hook) |
| PUT | /api/v1/site-tree/trees/{id} | TREES_FELLING.UPDATE | Works + TODO checks | Partial update with version (beforeUpdate hook) |
| POST | /api/v1/site-tree/trees/import | TREES_FELLING.CREATE | 501 TODO | Import a survey CSV (one row per tree). |

## Tables owned by this FR

| Table | Entity | File |
| --- | --- | --- |
| `site.trees` | `Tree` | `domain/Tree.java` |

The columns are in `src/main/resources/db/migration/V2026_12_14_09xx__site_tables.sql`.
Need a new column? Add a **new** migration (docs/06-database-guide.md), then add the field to the entity, the DTOs and the mapper.

## Business rules

- **BR-02** protected species need an approval reference before felling: `businessrules/br02_protected_species/ProtectedSpeciesRule.java`
- **BR-13** one approved volume formula (Smalian / Huber / Newton) and rounding for every m³: `businessrules/br13_volume_method/VolumeCalculator.java`

Call the rule class from your service. Never copy its logic.

## Your TODO list

- [ ] `service/TreeService.java` → `beforeCreate`: On create: BR-02 set is_protected from site.protected_species for the species; BR-13 compute est_volume_m3 with VolumeCalculator if girth and height are given.
- [ ] `service/TreeService.java` → `beforeUpdate`: block changes the current status does not allow.
- [ ] `service/TreeSurveyExtrasService.java` → `importCsv` (now 501): Import a survey CSV (one row per tree). Replace `JsonNode` with a DTO record.
- [ ] Tests: add `src/test/java/lk/timbertrack/site/fr11_tree_survey/` tests for every endpoint you finish (see docs/08-testing.md).

Find every place quickly: search the package for `TODO(FR-11)` and `NotImplementedYetException`.

## Folder layout

```
fr11_tree_survey/
├── api/          controllers (HTTP only) and api/dto (request and response records)
├── service/      business logic, mappers
├── domain/       JPA entities (one per table this FR owns)
└── repository/   Spring Data repositories (only services use them)
```

## Done when

- Every TODO above is ticked, and no `NotImplementedYetException` is left in this package.
- `./mvnw verify` passes, with tests for the happy path and each error case.
- The frontend screen in `src/modules/site-tree/fr-11-tree-survey` works against your endpoints.
