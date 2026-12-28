# FR-31 Stock movements and adjustments

| | |
| --- | --- |
| Package | `src/main/java/lk/timbertrack/inventory/fr31_stock_movements` |
| Java package | `lk.timbertrack.inventory.fr31_stock_movements` |
| Frontend folder | `src/modules/inventory/fr-31-stock-movements` in timber-frontend |
| Branch | `feature/fr-31-stock-movements` |
| Owner (week plan) | D16 |
| Permission area | `INVENTORY` |

Read [docs/16-developer-guide.md](../../../../../../../docs/16-developer-guide.md) (step-by-step guide) first if this is your first FR.

## Endpoints

"Works" = already runs end to end (try it in Swagger UI). "Works + TODO checks" = runs, but the business checks marked TODO
are still yours to add. "501 TODO" = returns `501 NOT_IMPLEMENTED` until you build it.

| Method | Path | Permission | State | What it does |
| --- | --- | --- | --- | --- |
| GET | /api/v1/inventory/stock-movements | INVENTORY.READ | Works | List inventory.stock_movements (paging, filters, sort, q) |
| GET | /api/v1/inventory/stock-movements/{id} | INVENTORY.READ | Works | Get one row |
| GET | /api/v1/inventory/stock-movements/adjustments | INVENTORY.READ | Works | List inventory.stock_adjustments (paging, filters, sort, q) |
| GET | /api/v1/inventory/stock-movements/adjustments/{id} | INVENTORY.READ | Works | Get one row |
| POST | /api/v1/inventory/stock-movements/adjustments | INVENTORY.CREATE | Works + TODO checks | Create (beforeCreate hook) |
| PUT | /api/v1/inventory/stock-movements/adjustments/{id} | INVENTORY.UPDATE | Works + TODO checks | Partial update with version (beforeUpdate hook) |
| POST | /api/v1/inventory/stock-movements/adjustments/{id}/approve | INVENTORY.APPROVE | Works + TODO checks | PENDING_APPROVAL → APPROVED. Approve the adjustment. BR-07 maker-checker; BR-05 stock must not go negative; then post an ADJUSTMENT movement and store movement_id (BR-09: adjust, never delete). |
| POST | /api/v1/inventory/stock-movements/adjustments/{id}/reject | INVENTORY.APPROVE | Works + TODO checks | PENDING_APPROVAL → REJECTED. Reject the adjustment. |
| POST | /api/v1/inventory/stock-movements/transfer | INVENTORY.CREATE | Works | Move stock between locations: one OUT and one IN movement in one transaction. BR-05 no negative stock. |
| GET | /api/v1/inventory/log-intake/{receiptId} | INVENTORY.READ | Works | How many logs of a confirmed receipt are in stock |
| POST | /api/v1/inventory/log-intake/{receiptId} | INVENTORY.CREATE | Works | Add the logs of a confirmed receipt (FR-24) to yard stock and mark them RECEIVED. Safe to repeat. |

## Tables owned by this FR

| Table | Entity | File |
| --- | --- | --- |
| `inventory.stock_movements` | `StockMovement` | `domain/StockMovement.java` |
| `inventory.stock_adjustments` | `StockAdjustment` | `domain/StockAdjustment.java` |

The columns are in `src/main/resources/db/migration/V2026_12_14_09xx__inventory_tables.sql`.
Need a new column? Add a **new** migration (docs/06-database-guide.md), then add the field to the entity, the DTOs and the mapper.

## Business rules

- **BR-05** stock never goes below zero (available = on hand - reserved): `businessrules/br05_no_negative_stock/StockAvailabilityRule.java`
- **BR-07** the person who created a record cannot approve it: `businessrules/br07_maker_checker/MakerCheckerRule.java`
- **BR-09** nothing is deleted: cancel, void, deactivate or adjust instead: `businessrules/br09_no_delete/NoDeletePolicy.java`

Call the rule class from your service. Never copy its logic.

## Your TODO list

- [ ] `service/StockAdjustmentService.java` → `beforeCreate`: check the new row against the business rules for this FR.
- [ ] `service/StockAdjustmentService.java` → `beforeUpdate`: block changes the current status does not allow.
- [ ] `service/StockAdjustmentService.java` → `approve`: call BR-05, BR-07, BR-09 before the status changes. Approve the adjustment. BR-07 maker-checker; BR-05 stock must not go negative; then post an ADJUSTMENT movement and store movement_id (BR-09: adjust, never delete).
- [ ] `service/StockAdjustmentService.java` → `reject`: Reject the adjustment.
- [x] `service/StockMovementsExtrasService.java` → `transfer`: Move stock between locations: one OUT and one IN movement in one transaction. BR-05 no negative stock. Replace `JsonNode` with a DTO record.
- [ ] Tests: add `src/test/java/lk/timbertrack/inventory/fr31_stock_movements/` tests for every endpoint you finish (see docs/08-testing.md).

Find every place quickly: search the package for `TODO(FR-31)` and `NotImplementedYetException`.

## Folder layout

```
fr31_stock_movements/
├── api/          controllers (HTTP only) and api/dto (request and response records)
├── service/      business logic, mappers
├── domain/       JPA entities (one per table this FR owns)
└── repository/   Spring Data repositories (only services use them)
```

## Done when

- Every TODO above is ticked, and no `NotImplementedYetException` is left in this package.
- `./mvnw verify` passes, with tests for the happy path and each error case.
- The frontend screen in `src/modules/inventory/fr-31-stock-movements` works against your endpoints.
