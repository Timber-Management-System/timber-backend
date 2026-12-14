# FR-44 Suppliers and purchase orders

| | |
| --- | --- |
| Package | `src/main/java/lk/timbertrack/procurement/fr44_suppliers_purchase_orders` |
| Java package | `lk.timbertrack.procurement.fr44_suppliers_purchase_orders` |
| Frontend folder | `src/modules/procurement/fr-44-suppliers-purchase-orders` in timber-frontend |
| Branch | `feature/fr-44-suppliers-purchase-orders` |
| Owner (week plan) | D21 |
| Permission area | `PROCUREMENT` |

Read [docs/16-developer-guide.md](../../../../../../../docs/16-developer-guide.md) (step-by-step guide) first if this is your first FR.

## Endpoints

"Works" = already runs end to end (try it in Swagger UI). "Works + TODO checks" = runs, but the business checks marked TODO
are still yours to add. "501 TODO" = returns `501 NOT_IMPLEMENTED` until you build it.

| Method | Path | Permission | State | What it does |
| --- | --- | --- | --- | --- |
| GET | /api/v1/procurement/suppliers | PROCUREMENT.READ | Works | List procurement.suppliers (paging, filters, sort, q) |
| GET | /api/v1/procurement/suppliers/{id} | PROCUREMENT.READ | Works | Get one row |
| POST | /api/v1/procurement/suppliers | PROCUREMENT.CREATE | Works + TODO checks | Create (beforeCreate hook) |
| PUT | /api/v1/procurement/suppliers/{id} | PROCUREMENT.UPDATE | Works + TODO checks | Partial update with version (beforeUpdate hook) |
| POST | /api/v1/procurement/suppliers/{id}/approve | PROCUREMENT.APPROVE | Works + TODO checks | PENDING/BLOCKED → APPROVED. Approve the supplier. |
| POST | /api/v1/procurement/suppliers/{id}/block | PROCUREMENT.APPROVE | Works + TODO checks | PENDING/APPROVED → BLOCKED. Block the supplier (store block_reason). |
| GET | /api/v1/procurement/purchase-orders | PROCUREMENT.READ | Works | List procurement.purchase_orders (paging, filters, sort, q) |
| GET | /api/v1/procurement/purchase-orders/{id} | PROCUREMENT.READ | Works | Get one row |
| POST | /api/v1/procurement/purchase-orders | PROCUREMENT.CREATE | Works + TODO checks | Create (beforeCreate hook) |
| PUT | /api/v1/procurement/purchase-orders/{id} | PROCUREMENT.UPDATE | Works + TODO checks | Partial update with version (beforeUpdate hook) |
| POST | /api/v1/procurement/purchase-orders/{id}/submit | PROCUREMENT.UPDATE | Works + TODO checks | DRAFT → PENDING. Send for approval. |
| POST | /api/v1/procurement/purchase-orders/{id}/approve | PROCUREMENT.APPROVE | Works + TODO checks | PENDING → APPROVED. Approve the PO. BR-07 maker-checker. |
| POST | /api/v1/procurement/purchase-orders/{id}/cancel | PROCUREMENT.APPROVE | Works + TODO checks | DRAFT/PENDING/APPROVED → CANCELLED. Cancel the PO. |
| GET | /api/v1/procurement/purchase-orders/{id}/lines | PROCUREMENT.READ | Works | List procurement.purchase_order_lines |
| POST | /api/v1/procurement/purchase-orders/{id}/lines | PROCUREMENT.UPDATE | Works + TODO checks | Add a procurement.purchase_order_lines row |

## Tables owned by this FR

| Table | Entity | File |
| --- | --- | --- |
| `procurement.suppliers` | `Supplier` | `domain/Supplier.java` |
| `procurement.purchase_orders` | `PurchaseOrder` | `domain/PurchaseOrder.java` |
| `procurement.purchase_order_lines` | `PurchaseOrderLine` | `domain/PurchaseOrderLine.java` |

The columns are in `src/main/resources/db/migration/V2026_12_14_09xx__procurement_tables.sql`.
Need a new column? Add a **new** migration (docs/06-database-guide.md), then add the field to the entity, the DTOs and the mapper.

## Business rules

- **BR-07** the person who created a record cannot approve it: `businessrules/br07_maker_checker/MakerCheckerRule.java`

Call the rule class from your service. Never copy its logic.

## Your TODO list

- [ ] `service/SupplierService.java` → `beforeCreate`: check the new row against the business rules for this FR.
- [ ] `service/SupplierService.java` → `beforeUpdate`: block changes the current status does not allow.
- [ ] `service/SupplierService.java` → `approve`: Approve the supplier.
- [ ] `service/SupplierService.java` → `block`: Block the supplier (store block_reason).
- [ ] `service/PurchaseOrderService.java` → `beforeCreate`: check the new row against the business rules for this FR.
- [ ] `service/PurchaseOrderService.java` → `beforeUpdate`: block changes the current status does not allow.
- [ ] `service/PurchaseOrderService.java` → `submit`: Send for approval.
- [ ] `service/PurchaseOrderService.java` → `approve`: call BR-07 before the status changes. Approve the PO. BR-07 maker-checker.
- [ ] `service/PurchaseOrderService.java` → `cancel`: Cancel the PO.
- [ ] `service/PurchaseOrderService.java` → `addPurchaseOrderLine`: check the parent status allows new lines.
- [ ] Tests: add `src/test/java/lk/timbertrack/procurement/fr44_suppliers_purchase_orders/` tests for every endpoint you finish (see docs/08-testing.md).

Find every place quickly: search the package for `TODO(FR-44)` and `NotImplementedYetException`.

## Folder layout

```
fr44_suppliers_purchase_orders/
├── api/          controllers (HTTP only) and api/dto (request and response records)
├── service/      business logic, mappers
├── domain/       JPA entities (one per table this FR owns)
└── repository/   Spring Data repositories (only services use them)
```

## Done when

- Every TODO above is ticked, and no `NotImplementedYetException` is left in this package.
- `./mvnw verify` passes, with tests for the happy path and each error case.
- The frontend screen in `src/modules/procurement/fr-44-suppliers-purchase-orders` works against your endpoints.
