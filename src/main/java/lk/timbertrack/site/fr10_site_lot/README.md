# FR-10 Site and lot

| | |
| --- | --- |
| Package | `src/main/java/lk/timbertrack/site/fr10_site_lot` |
| Java package | `lk.timbertrack.site.fr10_site_lot` |
| Frontend folder | `src/modules/site-tree/fr-10-site-lot` in timber-frontend |
| Branch | `feature/fr-10-site-lot` |
| Owner (week plan) | D06 |
| Permission area | `TREES_FELLING` |

Read [docs/16-developer-guide.md](../../../../../../../docs/16-developer-guide.md) (step-by-step guide) first if this is your first FR.

## Endpoints

"Works" = already runs end to end (try it in Swagger UI). "Works + TODO checks" = runs, but the business checks marked TODO
are still yours to add. "501 TODO" = returns `501 NOT_IMPLEMENTED` until you build it.

| Method | Path | Permission | State | What it does |
| --- | --- | --- | --- | --- |
| GET | /api/v1/site-tree/sites | TREES_FELLING.READ | Works | List site.sites (paging, filters, sort, q) |
| GET | /api/v1/site-tree/sites/{id} | TREES_FELLING.READ | Works | Get one row |
| POST | /api/v1/site-tree/sites | TREES_FELLING.CREATE | Works + TODO checks | Create (beforeCreate hook) |
| PUT | /api/v1/site-tree/sites/{id} | TREES_FELLING.UPDATE | Works + TODO checks | Partial update with version (beforeUpdate hook) |
| POST | /api/v1/site-tree/sites/{id}/close | TREES_FELLING.APPROVE | Works + TODO checks | ACTIVE/SURVEY_PENDING/QUOTA_USED → CLOSED. Close a site when work is finished. |
| GET | /api/v1/site-tree/sites/{id}/lots | TREES_FELLING.READ | Works | List site.lots |
| POST | /api/v1/site-tree/sites/{id}/lots | TREES_FELLING.UPDATE | Works + TODO checks | Add a site.lots row |

## Tables owned by this FR

| Table | Entity | File |
| --- | --- | --- |
| `site.sites` | `Site` | `domain/Site.java` |
| `site.lots` | `Lot` | `domain/Lot.java` |

The columns are in `src/main/resources/db/migration/V2026_12_14_09xx__site_tables.sql`.
Need a new column? Add a **new** migration (docs/06-database-guide.md), then add the field to the entity, the DTOs and the mapper.

## Business rules

No business rule is owned by this FR.

Call the rule class from your service. Never copy its logic.

## Your TODO list

- [ ] `service/SiteService.java` → `beforeCreate`: check the new row against the business rules for this FR.
- [ ] `service/SiteService.java` → `beforeUpdate`: block changes the current status does not allow.
- [ ] `service/SiteService.java` → `close`: Close a site when work is finished.
- [ ] `service/SiteService.java` → `addLot`: check the parent status allows new lots.
- [ ] Tests: add `src/test/java/lk/timbertrack/site/fr10_site_lot/` tests for every endpoint you finish (see docs/08-testing.md).

Find every place quickly: search the package for `TODO(FR-10)` and `NotImplementedYetException`.

## Folder layout

```
fr10_site_lot/
├── api/          controllers (HTTP only) and api/dto (request and response records)
├── service/      business logic, mappers
├── domain/       JPA entities (one per table this FR owns)
└── repository/   Spring Data repositories (only services use them)
```

## Done when

- Every TODO above is ticked, and no `NotImplementedYetException` is left in this package.
- `./mvnw verify` passes, with tests for the happy path and each error case.
- The frontend screen in `src/modules/site-tree/fr-10-site-lot` works against your endpoints.
