# FR-52 Inventory ageing report

| | |
| --- | --- |
| Package | `src/main/java/lk/timbertrack/reporting/fr52_inventory_ageing` |
| Java package | `lk.timbertrack.reporting.fr52_inventory_ageing` |
| Frontend folder | `src/modules/reports/fr-52-inventory-ageing` in timber-frontend |
| Branch | `feature/fr-52-inventory-ageing` |
| Owner (week plan) | D15 |
| Permission area | `REPORTS` |

Read [docs/16-developer-guide.md](../../../../../../../docs/16-developer-guide.md) (step-by-step guide) first if this is your first FR.

## Endpoints

"Works" = already runs end to end (try it in Swagger UI). "Works + TODO checks" = runs, but the business checks marked TODO
are still yours to add. "501 TODO" = returns `501 NOT_IMPLEMENTED` until you build it.

| Method | Path | Permission | State | What it does |
| --- | --- | --- | --- | --- |
| GET | /api/v1/reports/inventory-ageing | REPORTS.READ | Works | Stock by age bucket (0-30, 31-60, 61-90, 90+ days) and status. |

## Tables owned by this FR

None. This FR reads tables owned by other FRs through their services or with read-only SQL (JdbcTemplate) in its own service.

The columns are in `src/main/resources/db/migration/V2026_12_14_09xx__reporting_tables.sql`.
Need a new column? Add a **new** migration (docs/06-database-guide.md), then add the field to the entity, the DTOs and the mapper.

## Business rules

No business rule is owned by this FR.

Call the rule class from your service. Never copy its logic.

## Your TODO list

- [x] `service/InventoryAgeingService.java` → `report`: reads `inventory.stock_items` LEFT JOIN `inventory.locations`. Filters: `locationId`, `status`, `bucket`. Hides items with `on_hand_m3 <= 0`. DTO: `InventoryAgeingResponse` (`items`, `page`, `pageSize`, `totalItems`, `summary`).
- [x] Tests: `src/test/java/lk/timbertrack/reporting/fr52_inventory_ageing/InventoryAgeingApiTest.java`.

Find every place quickly: search the package for `TODO(FR-52)` and `NotImplementedYetException`.

## Folder layout

```
fr52_inventory_ageing/
├── api/          controllers (HTTP only) and api/dto (request and response records)
├── service/      business logic, mappers
├── domain/       JPA entities (one per table this FR owns)
└── repository/   Spring Data repositories (only services use them)
```

## Done when

- Every TODO above is ticked, and no `NotImplementedYetException` is left in this package.
- `./mvnw verify` passes, with tests for the happy path and each error case.
- The frontend screen in `src/modules/reports/fr-52-inventory-ageing` works against your endpoints.
