# FR-25 Processing orders

| | |
| --- | --- |
| Package | `src/main/java/lk/timbertrack/sawmill/fr25_processing_orders` |
| Java package | `lk.timbertrack.sawmill.fr25_processing_orders` |
| Frontend folder | `src/modules/sawmill/fr-25-processing-orders` in timber-frontend |
| Branch | `feature/fr-25-processing-orders` |
| Owner (week plan) | D13 |
| Permission area | `PRODUCTION` |

Read [docs/16-developer-guide.md](../../../../../../../docs/16-developer-guide.md) (step-by-step guide) first if this is your first FR.

## Endpoints

"Works" = already runs end to end (try it in Swagger UI). "Works + TODO checks" = runs, but the business checks marked TODO
are still yours to add. "501 TODO" = returns `501 NOT_IMPLEMENTED` until you build it.

| Method | Path | Permission | State | What it does |
| --- | --- | --- | --- | --- |
| GET | /api/v1/sawmill/processing-orders | PRODUCTION.READ | Works | List sawmill.processing_orders (paging, filters, sort, q) |
| GET | /api/v1/sawmill/processing-orders/{id} | PRODUCTION.READ | Works | Get one row |
| POST | /api/v1/sawmill/processing-orders | PRODUCTION.CREATE | Works + TODO checks | Create (beforeCreate hook) |
| PUT | /api/v1/sawmill/processing-orders/{id} | PRODUCTION.UPDATE | Works + TODO checks | Partial update with version (beforeUpdate hook) |
| POST | /api/v1/sawmill/processing-orders/{id}/release | PRODUCTION.APPROVE | Works + TODO checks | DRAFT → NOT_STARTED. Release the order to the floor. BR-05: input logs must be in stock. |
| POST | /api/v1/sawmill/processing-orders/{id}/start | PRODUCTION.UPDATE | Works + TODO checks | NOT_STARTED → IN_PROGRESS. Start processing. |
| POST | /api/v1/sawmill/processing-orders/{id}/complete | PRODUCTION.UPDATE | Works + TODO checks | IN_PROGRESS → COMPLETED. Complete the order. |
| POST | /api/v1/sawmill/processing-orders/{id}/cancel | PRODUCTION.APPROVE | Works + TODO checks | DRAFT/NOT_STARTED → CANCELLED. Cancel the order. |
| GET | /api/v1/sawmill/processing-orders/{id}/inputs | PRODUCTION.READ | Works | List sawmill.processing_inputs |
| POST | /api/v1/sawmill/processing-orders/{id}/inputs | PRODUCTION.UPDATE | Works + TODO checks | Add a sawmill.processing_inputs row |
| GET | /api/v1/sawmill/processing-orders/{id}/planned-outputs | PRODUCTION.READ | Works | List sawmill.planned_outputs |
| POST | /api/v1/sawmill/processing-orders/{id}/planned-outputs | PRODUCTION.UPDATE | Works + TODO checks | Add a sawmill.planned_outputs row |

## Tables owned by this FR

| Table | Entity | File |
| --- | --- | --- |
| `sawmill.processing_orders` | `ProcessingOrder` | `domain/ProcessingOrder.java` |
| `sawmill.processing_inputs` | `ProcessingInput` | `domain/ProcessingInput.java` |
| `sawmill.planned_outputs` | `PlannedOutput` | `domain/PlannedOutput.java` |

The columns are in `src/main/resources/db/migration/V2026_12_14_09xx__sawmill_tables.sql`.
Need a new column? Add a **new** migration (docs/06-database-guide.md), then add the field to the entity, the DTOs and the mapper.

## Business rules

- **BR-05** stock never goes below zero (available = on hand - reserved): `businessrules/br05_no_negative_stock/StockAvailabilityRule.java`

Call the rule class from your service. Never copy its logic.

## Your TODO list

- [ ] `service/ProcessingOrderService.java` → `beforeCreate`: check the new row against the business rules for this FR.
- [ ] `service/ProcessingOrderService.java` → `beforeUpdate`: block changes the current status does not allow.
- [ ] `service/ProcessingOrderService.java` → `release`: call BR-05 before the status changes. Release the order to the floor. BR-05: input logs must be in stock.
- [ ] `service/ProcessingOrderService.java` → `start`: Start processing.
- [ ] `service/ProcessingOrderService.java` → `complete`: Complete the order.
- [ ] `service/ProcessingOrderService.java` → `cancel`: Cancel the order.
- [ ] `service/ProcessingOrderService.java` → `addProcessingInput`: check the parent status allows new inputs.
- [ ] `service/ProcessingOrderService.java` → `addPlannedOutput`: check the parent status allows new planned-outputs.
- [ ] Tests: add `src/test/java/lk/timbertrack/sawmill/fr25_processing_orders/` tests for every endpoint you finish (see docs/08-testing.md).

Find every place quickly: search the package for `TODO(FR-25)` and `NotImplementedYetException`.

## Folder layout

```
fr25_processing_orders/
├── api/          controllers (HTTP only) and api/dto (request and response records)
├── service/      business logic, mappers
├── domain/       JPA entities (one per table this FR owns)
└── repository/   Spring Data repositories (only services use them)
```

## Done when

- Every TODO above is ticked, and no `NotImplementedYetException` is left in this package.
- `./mvnw verify` passes, with tests for the happy path and each error case.
- The frontend screen in `src/modules/sawmill/fr-25-processing-orders` works against your endpoints.
