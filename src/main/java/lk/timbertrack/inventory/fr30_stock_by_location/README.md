# FR-30 Stock by location

| | |
| --- | --- |
| Package | `src/main/java/lk/timbertrack/inventory/fr30_stock_by_location` |
| Java package | `lk.timbertrack.inventory.fr30_stock_by_location` |
| Frontend folder | `src/modules/inventory/fr-30-stock-by-location` in timber-frontend |
| Branch | `feature/fr-30-stock-by-location` |
| Owner (week plan) | D15 |
| Permission area | `INVENTORY` |

Read [docs/16-developer-guide.md](../../../../../../../docs/16-developer-guide.md) (step-by-step guide) first if this is your first FR.

## Endpoints

"Works" = already runs end to end (try it in Swagger UI). "Works + TODO checks" = runs, but the business checks marked TODO
are still yours to add. "501 TODO" = returns `501 NOT_IMPLEMENTED` until you build it.

| Method | Path | Permission | State | What it does |
| --- | --- | --- | --- | --- |
| GET | /api/v1/inventory/stock-by-location/locations | INVENTORY.READ | Works | List inventory.locations (paging, filters, sort, q) |
| GET | /api/v1/inventory/stock-by-location/locations/{id} | INVENTORY.READ | Works | Get one row |
| POST | /api/v1/inventory/stock-by-location/locations | INVENTORY.CREATE | Works + TODO checks | Create (beforeCreate hook) |
| PUT | /api/v1/inventory/stock-by-location/locations/{id} | INVENTORY.UPDATE | Works + TODO checks | Partial update with version (beforeUpdate hook) |
| GET | /api/v1/inventory/stock-by-location | INVENTORY.READ | 501 TODO | Stock grouped by location (and child locations), with m3 and value. |

## Tables owned by this FR

| Table | Entity | File |
| --- | --- | --- |
| `inventory.locations` | `Location` | `domain/Location.java` |

The columns are in `src/main/resources/db/migration/V2026_12_14_09xx__inventory_tables.sql`.
Need a new column? Add a **new** migration (docs/06-database-guide.md), then add the field to the entity, the DTOs and the mapper.

## Business rules

No business rule is owned by this FR.

Call the rule class from your service. Never copy its logic.

## Your TODO list

- [ ] `service/LocationService.java` → `beforeCreate`: check the new row against the business rules for this FR.
- [ ] `service/LocationService.java` → `beforeUpdate`: block changes the current status does not allow.
- [ ] `service/StockByLocationExtrasService.java` → `stockByLocation` (now 501): Stock grouped by location (and child locations), with m3 and value. Replace `JsonNode` with a DTO record.
- [ ] Tests: add `src/test/java/lk/timbertrack/inventory/fr30_stock_by_location/` tests for every endpoint you finish (see docs/08-testing.md).

Find every place quickly: search the package for `TODO(FR-30)` and `NotImplementedYetException`.

## Folder layout

```
fr30_stock_by_location/
├── api/          controllers (HTTP only) and api/dto (request and response records)
├── service/      business logic, mappers
├── domain/       JPA entities (one per table this FR owns)
└── repository/   Spring Data repositories (only services use them)
```

## Done when

- Every TODO above is ticked, and no `NotImplementedYetException` is left in this package.
- `./mvnw verify` passes, with tests for the happy path and each error case.
- The frontend screen in `src/modules/inventory/fr-30-stock-by-location` works against your endpoints.
