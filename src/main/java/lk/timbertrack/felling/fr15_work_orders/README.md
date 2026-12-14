# FR-15 Work orders

| | |
| --- | --- |
| Package | `src/main/java/lk/timbertrack/felling/fr15_work_orders` |
| Java package | `lk.timbertrack.felling.fr15_work_orders` |
| Frontend folder | `src/modules/felling/fr-15-work-orders` in timber-frontend |
| Branch | `feature/fr-15-work-orders` |
| Owner (week plan) | D08 |
| Permission area | `TREES_FELLING` |

Read [docs/16-developer-guide.md](../../../../../../../docs/16-developer-guide.md) (step-by-step guide) first if this is your first FR.

## Endpoints

"Works" = already runs end to end (try it in Swagger UI). "Works + TODO checks" = runs, but the business checks marked TODO
are still yours to add. "501 TODO" = returns `501 NOT_IMPLEMENTED` until you build it.

| Method | Path | Permission | State | What it does |
| --- | --- | --- | --- | --- |
| GET | /api/v1/felling/work-orders | TREES_FELLING.READ | Works | List felling.work_orders (paging, filters, sort, q) |
| GET | /api/v1/felling/work-orders/{id} | TREES_FELLING.READ | Works | Get one row |
| POST | /api/v1/felling/work-orders | TREES_FELLING.CREATE | Works + TODO checks | Create (beforeCreate hook) |
| PUT | /api/v1/felling/work-orders/{id} | TREES_FELLING.UPDATE | Works + TODO checks | Partial update with version (beforeUpdate hook) |
| POST | /api/v1/felling/work-orders/{id}/start | TREES_FELLING.UPDATE | Works + TODO checks | PLANNED → IN_PROGRESS. Start felling. BR-06: the felling permit must be ACTIVE and not expired. |
| POST | /api/v1/felling/work-orders/{id}/complete | TREES_FELLING.UPDATE | Works + TODO checks | IN_PROGRESS → COMPLETED. Mark the work order complete. |
| POST | /api/v1/felling/work-orders/{id}/cancel | TREES_FELLING.APPROVE | Works + TODO checks | PLANNED/IN_PROGRESS → CANCELLED. Cancel with a reason. |
| GET | /api/v1/felling/work-orders/{id}/trees | TREES_FELLING.READ | Works | List felling.work_order_trees |
| POST | /api/v1/felling/work-orders/{id}/trees | TREES_FELLING.UPDATE | Works + TODO checks | Add a felling.work_order_trees row |
| GET | /api/v1/felling/work-orders/{id}/equipment | TREES_FELLING.READ | Works | List felling.work_order_equipment |
| POST | /api/v1/felling/work-orders/{id}/equipment | TREES_FELLING.UPDATE | Works + TODO checks | Add a felling.work_order_equipment row |
| GET | /api/v1/felling/work-orders/{id}/events | TREES_FELLING.READ | Works | List felling.work_order_events |
| POST | /api/v1/felling/work-orders/{id}/events | TREES_FELLING.UPDATE | Works + TODO checks | Add a felling.work_order_events row |
| GET | /api/v1/felling/teams | TREES_FELLING.READ | Works | List felling.teams (paging, filters, sort, q) |
| GET | /api/v1/felling/teams/{id} | TREES_FELLING.READ | Works | Get one row |
| POST | /api/v1/felling/teams | TREES_FELLING.CREATE | Works + TODO checks | Create (beforeCreate hook) |
| PUT | /api/v1/felling/teams/{id} | TREES_FELLING.UPDATE | Works + TODO checks | Partial update with version (beforeUpdate hook) |
| GET | /api/v1/felling/coordinators | TREES_FELLING.READ | 501 TODO | Users who can lead a felling team (for the team leader dropdown). |

## Tables owned by this FR

| Table | Entity | File |
| --- | --- | --- |
| `felling.work_orders` | `WorkOrder` | `domain/WorkOrder.java` |
| `felling.work_order_trees` | `WorkOrderTree` | `domain/WorkOrderTree.java` |
| `felling.work_order_equipment` | `WorkOrderEquipment` | `domain/WorkOrderEquipment.java` |
| `felling.work_order_events` | `WorkOrderEvent` | `domain/WorkOrderEvent.java` |
| `felling.teams` | `Team` | `domain/Team.java` |

The columns are in `src/main/resources/db/migration/V2026_12_14_09xx__felling_tables.sql`.
Need a new column? Add a **new** migration (docs/06-database-guide.md), then add the field to the entity, the DTOs and the mapper.

## Business rules

- **BR-02** protected species need an approval reference before felling: `businessrules/br02_protected_species/ProtectedSpeciesRule.java`
- **BR-06** expired or suspended licences and permits block new work: `businessrules/br06_expired_licence_block/ExpiredLicenceBlockRule.java`

Call the rule class from your service. Never copy its logic.

## Your TODO list

- [ ] `service/WorkOrderService.java` → `beforeCreate`: check the new row against the business rules for this FR.
- [ ] `service/WorkOrderService.java` → `beforeUpdate`: block changes the current status does not allow.
- [ ] `service/WorkOrderService.java` → `start`: call BR-06 before the status changes. Start felling. BR-06: the felling permit must be ACTIVE and not expired.
- [ ] `service/WorkOrderService.java` → `complete`: Mark the work order complete.
- [ ] `service/WorkOrderService.java` → `cancel`: Cancel with a reason.
- [ ] `service/WorkOrderService.java` → `addWorkOrderTree`: check the parent status allows new trees.
- [ ] `service/WorkOrderService.java` → `addWorkOrderEquipment`: check the parent status allows new equipment.
- [ ] `service/WorkOrderService.java` → `addWorkOrderEvent`: check the parent status allows new events.
- [ ] `service/TeamService.java` → `beforeCreate`: check the new row against the business rules for this FR.
- [ ] `service/TeamService.java` → `beforeUpdate`: block changes the current status does not allow.
- [ ] `service/WorkOrdersExtrasService.java` → `coordinators` (now 501): Users who can lead a felling team (for the team leader dropdown). Replace `JsonNode` with a DTO record.
- [ ] Tests: add `src/test/java/lk/timbertrack/felling/fr15_work_orders/` tests for every endpoint you finish (see docs/08-testing.md).

Find every place quickly: search the package for `TODO(FR-15)` and `NotImplementedYetException`.

## Folder layout

```
fr15_work_orders/
├── api/          controllers (HTTP only) and api/dto (request and response records)
├── service/      business logic, mappers
├── domain/       JPA entities (one per table this FR owns)
└── repository/   Spring Data repositories (only services use them)
```

## Done when

- Every TODO above is ticked, and no `NotImplementedYetException` is left in this package.
- `./mvnw verify` passes, with tests for the happy path and each error case.
- The frontend screen in `src/modules/felling/fr-15-work-orders` works against your endpoints.
