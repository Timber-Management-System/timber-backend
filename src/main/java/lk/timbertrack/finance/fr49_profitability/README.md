# FR-49 Profitability

| | |
| --- | --- |
| Package | `src/main/java/lk/timbertrack/finance/fr49_profitability` |
| Java package | `lk.timbertrack.finance.fr49_profitability` |
| Frontend folder | `src/modules/finance/fr-49-profitability` in timber-frontend |
| Branch | `feature/fr-49-profitability` |
| Owner (week plan) | D22 |
| Permission area | `INVOICES_PAYMENTS` |

Read [docs/16-developer-guide.md](../../../../../../../docs/16-developer-guide.md) (step-by-step guide) first if this is your first FR.

## Endpoints

"Works" = already runs end to end (try it in Swagger UI). "Works + TODO checks" = runs, but the business checks marked TODO
are still yours to add. "501 TODO" = returns `501 NOT_IMPLEMENTED` until you build it.

| Method | Path | Permission | State | What it does |
| --- | --- | --- | --- | --- |
| GET | /api/v1/finance/profitability/margin-settings | INVOICES_PAYMENTS.READ | Works | List finance.margin_settings (paging, filters, sort, q) |
| GET | /api/v1/finance/profitability/margin-settings/{id} | INVOICES_PAYMENTS.READ | Works | Get one row |
| POST | /api/v1/finance/profitability/margin-settings | INVOICES_PAYMENTS.CREATE | Works + TODO checks | Create (beforeCreate hook) |
| PUT | /api/v1/finance/profitability/margin-settings/{id} | INVOICES_PAYMENTS.UPDATE | Works + TODO checks | Partial update with version (beforeUpdate hook) |
| GET | /api/v1/finance/profitability | INVOICES_PAYMENTS.READ | 501 TODO | Revenue, cost and margin % by customer, species, product and period; flag rows under warning_margin_pct. |

## Tables owned by this FR

| Table | Entity | File |
| --- | --- | --- |
| `finance.margin_settings` | `MarginSetting` | `domain/MarginSetting.java` |

The columns are in `src/main/resources/db/migration/V2026_12_14_09xx__finance_tables.sql`.
Need a new column? Add a **new** migration (docs/06-database-guide.md), then add the field to the entity, the DTOs and the mapper.

## Business rules

No business rule is owned by this FR.

Call the rule class from your service. Never copy its logic.

## Your TODO list

- [ ] `service/MarginSettingService.java` → `beforeCreate`: check the new row against the business rules for this FR.
- [ ] `service/MarginSettingService.java` → `beforeUpdate`: block changes the current status does not allow.
- [ ] `service/ProfitabilityExtrasService.java` → `profitability` (now 501): Revenue, cost and margin % by customer, species, product and period; flag rows under warning_margin_pct. Replace `JsonNode` with a DTO record.
- [ ] Tests: add `src/test/java/lk/timbertrack/finance/fr49_profitability/` tests for every endpoint you finish (see docs/08-testing.md).

Find every place quickly: search the package for `TODO(FR-49)` and `NotImplementedYetException`.

## Folder layout

```
fr49_profitability/
├── api/          controllers (HTTP only) and api/dto (request and response records)
├── service/      business logic, mappers
├── domain/       JPA entities (one per table this FR owns)
└── repository/   Spring Data repositories (only services use them)
```

## Done when

- Every TODO above is ticked, and no `NotImplementedYetException` is left in this package.
- `./mvnw verify` passes, with tests for the happy path and each error case.
- The frontend screen in `src/modules/finance/fr-49-profitability` works against your endpoints.
