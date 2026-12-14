# FR-35 Customers

| | |
| --- | --- |
| Package | `src/main/java/lk/timbertrack/sales/fr35_customers` |
| Java package | `lk.timbertrack.sales.fr35_customers` |
| Frontend folder | `src/modules/sales/fr-35-customers` in timber-frontend |
| Branch | `feature/fr-35-customers` |
| Owner (week plan) | D17 |
| Permission area | `CUSTOMERS_SALES` |

Read [docs/16-developer-guide.md](../../../../../../../docs/16-developer-guide.md) (step-by-step guide) first if this is your first FR.

## Endpoints

"Works" = already runs end to end (try it in Swagger UI). "Works + TODO checks" = runs, but the business checks marked TODO
are still yours to add. "501 TODO" = returns `501 NOT_IMPLEMENTED` until you build it.

| Method | Path | Permission | State | What it does |
| --- | --- | --- | --- | --- |
| GET | /api/v1/sales/customers | CUSTOMERS_SALES.READ | Works | List sales.customers (paging, filters, sort, q) |
| GET | /api/v1/sales/customers/{id} | CUSTOMERS_SALES.READ | Works | Get one row |
| POST | /api/v1/sales/customers | CUSTOMERS_SALES.CREATE | Works + TODO checks | Create (beforeCreate hook) |
| PUT | /api/v1/sales/customers/{id} | CUSTOMERS_SALES.UPDATE | Works + TODO checks | Partial update with version (beforeUpdate hook) |

## Tables owned by this FR

| Table | Entity | File |
| --- | --- | --- |
| `sales.customers` | `Customer` | `domain/Customer.java` |

The columns are in `src/main/resources/db/migration/V2026_12_14_09xx__sales_tables.sql`.
Need a new column? Add a **new** migration (docs/06-database-guide.md), then add the field to the entity, the DTOs and the mapper.

## Business rules

- **BR-08** orders over the credit limit, or for a customer on hold, need an approved override: `businessrules/br08_credit_limit/CreditLimitRule.java`

Call the rule class from your service. Never copy its logic.

## Your TODO list

- [ ] `service/CustomerService.java` → `beforeCreate`: check the new row against the business rules for this FR.
- [ ] `service/CustomerService.java` → `beforeUpdate`: block changes the current status does not allow.
- [ ] Tests: add `src/test/java/lk/timbertrack/sales/fr35_customers/` tests for every endpoint you finish (see docs/08-testing.md).

Find every place quickly: search the package for `TODO(FR-35)` and `NotImplementedYetException`.

## Folder layout

```
fr35_customers/
├── api/          controllers (HTTP only) and api/dto (request and response records)
├── service/      business logic, mappers
├── domain/       JPA entities (one per table this FR owns)
└── repository/   Spring Data repositories (only services use them)
```

## Done when

- Every TODO above is ticked, and no `NotImplementedYetException` is left in this package.
- `./mvnw verify` passes, with tests for the happy path and each error case.
- The frontend screen in `src/modules/sales/fr-35-customers` works against your endpoints.
