# FR-42 Customer portal (WR-09)

| | |
| --- | --- |
| Package | `src/main/java/lk/timbertrack/sales/fr42_customer_portal` |
| Java package | `lk.timbertrack.sales.fr42_customer_portal` |
| Frontend folder | `src/modules/sales/fr-42-customer-portal` in timber-frontend |
| Branch | `feature/fr-42-customer-portal` |
| Owner (week plan) | D20 |
| Permission area | `CUSTOMERS_SALES` |

Read [docs/16-developer-guide.md](../../../../../../../docs/16-developer-guide.md) (step-by-step guide) first if this is your first FR.

## Endpoints

"Works" = already runs end to end (try it in Swagger UI). "Works + TODO checks" = runs, but the business checks marked TODO
are still yours to add. "501 TODO" = returns `501 NOT_IMPLEMENTED` until you build it.

| Method | Path | Permission | State | What it does |
| --- | --- | --- | --- | --- |
| GET | /api/v1/sales/portal-access | CUSTOMERS_SALES.READ | 501 TODO | Customers and their portal access state. |
| PUT | /api/v1/sales/portal-access/{customerId} | CUSTOMERS_SALES.UPDATE | 501 TODO | Grant or revoke portal access: create or deactivate a CUSTOMER user linked by users.customer_id. |
| GET | /api/v1/portal/account | CUSTOMERS_SALES.AUTHENTICATED | 501 TODO | Portal home for the signed-in customer: orders, invoices, balance. Only rows where customer_id = the user's customer_id. |
| GET | /api/v1/portal/cases | CUSTOMERS_SALES.AUTHENTICATED | 501 TODO | The signed-in customer's cases. |
| POST | /api/v1/portal/cases | CUSTOMERS_SALES.AUTHENTICATED | 501 TODO | Customer raises a return or complaint (creates a sales.cases row, channel PORTAL). |

## Tables owned by this FR

None. This FR reads tables owned by other FRs through their services or with read-only SQL (JdbcTemplate) in its own service.

The columns are in `src/main/resources/db/migration/V2026_12_14_09xx__reporting_tables.sql`.
Need a new column? Add a **new** migration (docs/06-database-guide.md), then add the field to the entity, the DTOs and the mapper.

## Business rules

No business rule is owned by this FR.

Call the rule class from your service. Never copy its logic.

## Your TODO list

- [ ] `service/CustomerPortalService.java` → `listAccess` (now 501): Customers and their portal access state. Replace `JsonNode` with a DTO record.
- [ ] `service/CustomerPortalService.java` → `setAccess` (now 501): Grant or revoke portal access: create or deactivate a CUSTOMER user linked by users.customer_id. Replace `JsonNode` with a DTO record.
- [ ] `service/CustomerPortalService.java` → `account` (now 501): Portal home for the signed-in customer: orders, invoices, balance. Only rows where customer_id = the user's customer_id. Replace `JsonNode` with a DTO record.
- [ ] `service/CustomerPortalService.java` → `myCases` (now 501): The signed-in customer's cases. Replace `JsonNode` with a DTO record.
- [ ] `service/CustomerPortalService.java` → `raiseCase` (now 501): Customer raises a return or complaint (creates a sales.cases row, channel PORTAL). Replace `JsonNode` with a DTO record.
- [ ] Tests: add `src/test/java/lk/timbertrack/sales/fr42_customer_portal/` tests for every endpoint you finish (see docs/08-testing.md).

Find every place quickly: search the package for `TODO(FR-42)` and `NotImplementedYetException`.

## Folder layout

```
fr42_customer_portal/
├── api/          controllers (HTTP only) and api/dto (request and response records)
├── service/      business logic, mappers
├── domain/       JPA entities (one per table this FR owns)
└── repository/   Spring Data repositories (only services use them)
```

## Done when

- Every TODO above is ticked, and no `NotImplementedYetException` is left in this package.
- `./mvnw verify` passes, with tests for the happy path and each error case.
- The frontend screen in `src/modules/sales/fr-42-customer-portal` works against your endpoints.
