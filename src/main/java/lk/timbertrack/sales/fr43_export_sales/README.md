# FR-43 Export sales

| | |
| --- | --- |
| Package | `src/main/java/lk/timbertrack/sales/fr43_export_sales` |
| Java package | `lk.timbertrack.sales.fr43_export_sales` |
| Frontend folder | `src/modules/sales/fr-43-export-sales` in timber-frontend |
| Branch | `feature/fr-43-export-sales` |
| Owner (week plan) | D18 |
| Permission area | `CUSTOMERS_SALES` |

Read [docs/16-developer-guide.md](../../../../../../../docs/16-developer-guide.md) (step-by-step guide) first if this is your first FR.

## Endpoints

"Works" = already runs end to end (try it in Swagger UI). "Works + TODO checks" = runs, but the business checks marked TODO
are still yours to add. "501 TODO" = returns `501 NOT_IMPLEMENTED` until you build it.

| Method | Path | Permission | State | What it does |
| --- | --- | --- | --- | --- |
| GET | /api/v1/sales/export-sales | CUSTOMERS_SALES.READ | Works | List sales.export_sales (paging, filters, sort, q) |
| GET | /api/v1/sales/export-sales/{id} | CUSTOMERS_SALES.READ | Works | Get one row |
| POST | /api/v1/sales/export-sales | CUSTOMERS_SALES.CREATE | Works + TODO checks | Create (beforeCreate hook) |
| PUT | /api/v1/sales/export-sales/{id} | CUSTOMERS_SALES.UPDATE | Works + TODO checks | Partial update with version (beforeUpdate hook) |
| POST | /api/v1/sales/export-sales/{id}/submit-docs | CUSTOMERS_SALES.UPDATE | Works + TODO checks | DRAFT/REVISION_REQUIRED → PENDING_DOCS. Send the documents for checking. |
| POST | /api/v1/sales/export-sales/{id}/docs-ready | CUSTOMERS_SALES.APPROVE | Works + TODO checks | PENDING_DOCS → DOCS_READY. BR-12: every required export document is VERIFIED. |
| POST | /api/v1/sales/export-sales/{id}/request-revision | CUSTOMERS_SALES.APPROVE | Works + TODO checks | PENDING_DOCS → REVISION_REQUIRED. Send back for corrections. |
| POST | /api/v1/sales/export-sales/{id}/dispatch | CUSTOMERS_SALES.UPDATE | Works + TODO checks | DOCS_READY → DISPATCHED. Ship the container. BR-12 again before leaving. |
| POST | /api/v1/sales/export-sales/{id}/cancel | CUSTOMERS_SALES.APPROVE | Works + TODO checks | DRAFT/PENDING_DOCS/REVISION_REQUIRED → CANCELLED. Cancel the export sale. |
| GET | /api/v1/sales/export-sales/{id}/documents | CUSTOMERS_SALES.READ | Works | List sales.export_documents |
| POST | /api/v1/sales/export-sales/{id}/documents | CUSTOMERS_SALES.UPDATE | Works + TODO checks | Add a sales.export_documents row |

## Tables owned by this FR

| Table | Entity | File |
| --- | --- | --- |
| `sales.export_sales` | `ExportSale` | `domain/ExportSale.java` |
| `sales.export_documents` | `ExportDocument` | `domain/ExportDocument.java` |

The columns are in `src/main/resources/db/migration/V2026_12_14_09xx__sales_tables.sql`.
Need a new column? Add a **new** migration (docs/06-database-guide.md), then add the field to the entity, the DTOs and the mapper.

## Business rules

- **BR-12** an export order can only be dispatched when every required document is VERIFIED: `businessrules/br12_export_documents/ExportDocumentsRule.java`

Call the rule class from your service. Never copy its logic.

## Your TODO list

- [ ] `service/ExportSaleService.java` → `beforeCreate`: check the new row against the business rules for this FR.
- [ ] `service/ExportSaleService.java` → `beforeUpdate`: block changes the current status does not allow.
- [ ] `service/ExportSaleService.java` → `submit-docs`: Send the documents for checking.
- [ ] `service/ExportSaleService.java` → `docs-ready`: call BR-12 before the status changes. BR-12: every required export document is VERIFIED.
- [ ] `service/ExportSaleService.java` → `request-revision`: Send back for corrections.
- [ ] `service/ExportSaleService.java` → `dispatch`: call BR-12 before the status changes. Ship the container. BR-12 again before leaving.
- [ ] `service/ExportSaleService.java` → `cancel`: Cancel the export sale.
- [ ] `service/ExportSaleService.java` → `addExportDocument`: check the parent status allows new documents.
- [ ] Tests: add `src/test/java/lk/timbertrack/sales/fr43_export_sales/` tests for every endpoint you finish (see docs/08-testing.md).

Find every place quickly: search the package for `TODO(FR-43)` and `NotImplementedYetException`.

## Folder layout

```
fr43_export_sales/
├── api/          controllers (HTTP only) and api/dto (request and response records)
├── service/      business logic, mappers
├── domain/       JPA entities (one per table this FR owns)
└── repository/   Spring Data repositories (only services use them)
```

## Done when

- Every TODO above is ticked, and no `NotImplementedYetException` is left in this package.
- `./mvnw verify` passes, with tests for the happy path and each error case.
- The frontend screen in `src/modules/sales/fr-43-export-sales` works against your endpoints.
