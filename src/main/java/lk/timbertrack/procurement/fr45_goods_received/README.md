# FR-45 Goods received

| | |
| --- | --- |
| Package | `src/main/java/lk/timbertrack/procurement/fr45_goods_received` |
| Java package | `lk.timbertrack.procurement.fr45_goods_received` |
| Frontend folder | `src/modules/procurement/fr-45-goods-received` in timber-frontend |
| Branch | `feature/fr-45-goods-received` |
| Owner (week plan) | D21 |
| Permission area | `PROCUREMENT` |

Read [docs/16-developer-guide.md](../../../../../../../docs/16-developer-guide.md) (step-by-step guide) first if this is your first FR.

## Endpoints

"Works" = already runs end to end (try it in Swagger UI). "Works + TODO checks" = runs, but the business checks marked TODO
are still yours to add. "501 TODO" = returns `501 NOT_IMPLEMENTED` until you build it.

| Method | Path | Permission | State | What it does |
| --- | --- | --- | --- | --- |
| GET | /api/v1/procurement/goods-received | PROCUREMENT.READ | Works | List procurement.goods_received (paging, filters, sort, q) |
| GET | /api/v1/procurement/goods-received/{id} | PROCUREMENT.READ | Works | Get one row |
| POST | /api/v1/procurement/goods-received | PROCUREMENT.CREATE | Works + TODO checks | Create (beforeCreate hook) |
| PUT | /api/v1/procurement/goods-received/{id} | PROCUREMENT.UPDATE | Works + TODO checks | Partial update with version (beforeUpdate hook) |
| POST | /api/v1/procurement/goods-received/{id}/post | PROCUREMENT.APPROVE | Works + TODO checks | DRAFT → POSTED. Post the GRN: update purchase_order_lines.received_qty and post an IN stock movement per line (FR-31). |
| GET | /api/v1/procurement/goods-received/{id}/lines | PROCUREMENT.READ | Works | List procurement.goods_received_lines |
| POST | /api/v1/procurement/goods-received/{id}/lines | PROCUREMENT.UPDATE | Works + TODO checks | Add a procurement.goods_received_lines row |

## Tables owned by this FR

| Table | Entity | File |
| --- | --- | --- |
| `procurement.goods_received` | `GoodsReceived` | `domain/GoodsReceived.java` |
| `procurement.goods_received_lines` | `GoodsReceivedLine` | `domain/GoodsReceivedLine.java` |

The columns are in `src/main/resources/db/migration/V2026_12_14_09xx__procurement_tables.sql`.
Need a new column? Add a **new** migration (docs/06-database-guide.md), then add the field to the entity, the DTOs and the mapper.

## Business rules

- **BR-05** stock never goes below zero (available = on hand - reserved): `businessrules/br05_no_negative_stock/StockAvailabilityRule.java`

Call the rule class from your service. Never copy its logic.

## Your TODO list

- [ ] `service/GoodsReceivedService.java` → `beforeCreate`: check the new row against the business rules for this FR.
- [ ] `service/GoodsReceivedService.java` → `beforeUpdate`: block changes the current status does not allow.
- [ ] `service/GoodsReceivedService.java` → `post`: Post the GRN: update purchase_order_lines.received_qty and post an IN stock movement per line (FR-31).
- [ ] `service/GoodsReceivedService.java` → `addGoodsReceivedLine`: check the parent status allows new lines.
- [ ] Tests: add `src/test/java/lk/timbertrack/procurement/fr45_goods_received/` tests for every endpoint you finish (see docs/08-testing.md).

Find every place quickly: search the package for `TODO(FR-45)` and `NotImplementedYetException`.

## Folder layout

```
fr45_goods_received/
├── api/          controllers (HTTP only) and api/dto (request and response records)
├── service/      business logic, mappers
├── domain/       JPA entities (one per table this FR owns)
└── repository/   Spring Data repositories (only services use them)
```

## Done when

- Every TODO above is ticked, and no `NotImplementedYetException` is left in this package.
- `./mvnw verify` passes, with tests for the happy path and each error case.
- The frontend screen in `src/modules/procurement/fr-45-goods-received` works against your endpoints.
