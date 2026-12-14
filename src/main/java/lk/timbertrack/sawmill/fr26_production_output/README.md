# FR-26 Production output

| | |
| --- | --- |
| Package | `src/main/java/lk/timbertrack/sawmill/fr26_production_output` |
| Java package | `lk.timbertrack.sawmill.fr26_production_output` |
| Frontend folder | `src/modules/sawmill/fr-26-production-output` in timber-frontend |
| Branch | `feature/fr-26-production-output` |
| Owner (week plan) | D14 |
| Permission area | `PRODUCTION` |

Read [docs/16-developer-guide.md](../../../../../../../docs/16-developer-guide.md) (step-by-step guide) first if this is your first FR.

## Endpoints

"Works" = already runs end to end (try it in Swagger UI). "Works + TODO checks" = runs, but the business checks marked TODO
are still yours to add. "501 TODO" = returns `501 NOT_IMPLEMENTED` until you build it.

| Method | Path | Permission | State | What it does |
| --- | --- | --- | --- | --- |
| GET | /api/v1/sawmill/production-output | PRODUCTION.READ | Works | List sawmill.production_outputs (paging, filters, sort, q) |
| GET | /api/v1/sawmill/production-output/{id} | PRODUCTION.READ | Works | Get one row |
| POST | /api/v1/sawmill/production-output | PRODUCTION.CREATE | Works + TODO checks | Create (beforeCreate hook) |
| PUT | /api/v1/sawmill/production-output/{id} | PRODUCTION.UPDATE | Works + TODO checks | Partial update with version (beforeUpdate hook) |
| POST | /api/v1/sawmill/production-output/{id}/save | PRODUCTION.UPDATE | Works + TODO checks | DRAFT → SAVED. Save the output for review. |
| POST | /api/v1/sawmill/production-output/{id}/post | PRODUCTION.APPROVE | Works + TODO checks | SAVED → POSTED. Post to stock: BR-14 input = output + wastage within tolerance; create stock_items and PRODUCTION movements (FR-31). |
| GET | /api/v1/sawmill/production-output/{id}/lines | PRODUCTION.READ | Works | List sawmill.production_output_lines |
| POST | /api/v1/sawmill/production-output/{id}/lines | PRODUCTION.UPDATE | Works + TODO checks | Add a sawmill.production_output_lines row |
| GET | /api/v1/sawmill/production-output/{id}/wastage | PRODUCTION.READ | Works | List sawmill.production_wastage |
| POST | /api/v1/sawmill/production-output/{id}/wastage | PRODUCTION.UPDATE | Works + TODO checks | Add a sawmill.production_wastage row |

## Tables owned by this FR

| Table | Entity | File |
| --- | --- | --- |
| `sawmill.production_outputs` | `ProductionOutput` | `domain/ProductionOutput.java` |
| `sawmill.production_output_lines` | `ProductionOutputLine` | `domain/ProductionOutputLine.java` |
| `sawmill.production_wastage` | `ProductionWastage` | `domain/ProductionWastage.java` |

The columns are in `src/main/resources/db/migration/V2026_12_14_09xx__sawmill_tables.sql`.
Need a new column? Add a **new** migration (docs/06-database-guide.md), then add the field to the entity, the DTOs and the mapper.

## Business rules

- **BR-14** input m³ = output m³ + wastage m³ within tolerance: `businessrules/br14_yield_wastage/YieldWastageRule.java`

Call the rule class from your service. Never copy its logic.

## Your TODO list

- [ ] `service/ProductionOutputService.java` → `beforeCreate`: check the new row against the business rules for this FR.
- [ ] `service/ProductionOutputService.java` → `beforeUpdate`: block changes the current status does not allow.
- [ ] `service/ProductionOutputService.java` → `save`: Save the output for review.
- [ ] `service/ProductionOutputService.java` → `post`: call BR-14 before the status changes. Post to stock: BR-14 input = output + wastage within tolerance; create stock_items and PRODUCTION movements (FR-31).
- [ ] `service/ProductionOutputService.java` → `addProductionOutputLine`: check the parent status allows new lines.
- [ ] `service/ProductionOutputService.java` → `addProductionWastage`: check the parent status allows new wastage.
- [ ] Tests: add `src/test/java/lk/timbertrack/sawmill/fr26_production_output/` tests for every endpoint you finish (see docs/08-testing.md).

Find every place quickly: search the package for `TODO(FR-26)` and `NotImplementedYetException`.

## Folder layout

```
fr26_production_output/
├── api/          controllers (HTTP only) and api/dto (request and response records)
├── service/      business logic, mappers
├── domain/       JPA entities (one per table this FR owns)
└── repository/   Spring Data repositories (only services use them)
```

## Done when

- Every TODO above is ticked, and no `NotImplementedYetException` is left in this package.
- `./mvnw verify` passes, with tests for the happy path and each error case.
- The frontend screen in `src/modules/sawmill/fr-26-production-output` works against your endpoints.
