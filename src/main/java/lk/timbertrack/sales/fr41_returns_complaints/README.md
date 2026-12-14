# FR-41 Returns and complaints

| | |
| --- | --- |
| Package | `src/main/java/lk/timbertrack/sales/fr41_returns_complaints` |
| Java package | `lk.timbertrack.sales.fr41_returns_complaints` |
| Frontend folder | `src/modules/sales/fr-41-returns-complaints` in timber-frontend |
| Branch | `feature/fr-41-returns-complaints` |
| Owner (week plan) | D20 |
| Permission area | `CUSTOMERS_SALES` |

Read [docs/16-developer-guide.md](../../../../../../../docs/16-developer-guide.md) (step-by-step guide) first if this is your first FR.

## Endpoints

"Works" = already runs end to end (try it in Swagger UI). "Works + TODO checks" = runs, but the business checks marked TODO
are still yours to add. "501 TODO" = returns `501 NOT_IMPLEMENTED` until you build it.

| Method | Path | Permission | State | What it does |
| --- | --- | --- | --- | --- |
| GET | /api/v1/sales/cases | CUSTOMERS_SALES.READ | Works | List sales.cases (paging, filters, sort, q) |
| GET | /api/v1/sales/cases/{id} | CUSTOMERS_SALES.READ | Works | Get one row |
| POST | /api/v1/sales/cases | CUSTOMERS_SALES.CREATE | Works + TODO checks | Create (beforeCreate hook) |
| PUT | /api/v1/sales/cases/{id} | CUSTOMERS_SALES.UPDATE | Works + TODO checks | Partial update with version (beforeUpdate hook) |
| POST | /api/v1/sales/cases/{id}/inspect | CUSTOMERS_SALES.UPDATE | Works + TODO checks | OPEN → INSPECTION. Start the inspection. |
| POST | /api/v1/sales/cases/{id}/propose | CUSTOMERS_SALES.UPDATE | Works + TODO checks | INSPECTION → AWAITING_APPROVAL. Propose a resolution. |
| POST | /api/v1/sales/cases/{id}/resolve | CUSTOMERS_SALES.APPROVE | Works + TODO checks | AWAITING_APPROVAL → RESOLVED. Approve the resolution (credit note / replacement). BR-07 maker-checker on the resolution. |
| POST | /api/v1/sales/cases/{id}/reject | CUSTOMERS_SALES.APPROVE | Works + TODO checks | INSPECTION/AWAITING_APPROVAL → REJECTED. Reject the claim. |
| POST | /api/v1/sales/cases/{id}/close | CUSTOMERS_SALES.UPDATE | Works + TODO checks | RESOLVED/REJECTED → CLOSED. Close the case. |
| GET | /api/v1/sales/cases/{id}/items | CUSTOMERS_SALES.READ | Works | List sales.case_items |
| POST | /api/v1/sales/cases/{id}/items | CUSTOMERS_SALES.UPDATE | Works + TODO checks | Add a sales.case_items row |
| GET | /api/v1/sales/cases/{id}/inspections | CUSTOMERS_SALES.READ | Works | List sales.case_inspections |
| POST | /api/v1/sales/cases/{id}/inspections | CUSTOMERS_SALES.UPDATE | Works + TODO checks | Add a sales.case_inspections row |
| GET | /api/v1/sales/cases/{id}/resolutions | CUSTOMERS_SALES.READ | Works | List sales.case_resolutions |
| POST | /api/v1/sales/cases/{id}/resolutions | CUSTOMERS_SALES.UPDATE | Works + TODO checks | Add a sales.case_resolutions row |
| GET | /api/v1/sales/cases/{id}/messages | CUSTOMERS_SALES.READ | Works | List sales.case_messages |
| POST | /api/v1/sales/cases/{id}/messages | CUSTOMERS_SALES.UPDATE | Works + TODO checks | Add a sales.case_messages row |
| GET | /api/v1/sales/credit-notes | CUSTOMERS_SALES.READ | Works | List sales.credit_notes (paging, filters, sort, q) |
| GET | /api/v1/sales/credit-notes/{id} | CUSTOMERS_SALES.READ | Works | Get one row |
| POST | /api/v1/sales/credit-notes | CUSTOMERS_SALES.CREATE | Works + TODO checks | Create (beforeCreate hook) |
| PUT | /api/v1/sales/credit-notes/{id} | CUSTOMERS_SALES.UPDATE | Works + TODO checks | Partial update with version (beforeUpdate hook) |
| POST | /api/v1/sales/credit-notes/{id}/submit | CUSTOMERS_SALES.UPDATE | Works + TODO checks | DRAFT → SUBMITTED. Send for approval. |
| POST | /api/v1/sales/credit-notes/{id}/approve | CUSTOMERS_SALES.APPROVE | Works + TODO checks | SUBMITTED → APPROVED. Approve the credit note. BR-07 maker-checker. |
| POST | /api/v1/sales/credit-notes/{id}/void | CUSTOMERS_SALES.APPROVE | Works + TODO checks | DRAFT/SUBMITTED → VOID. Void (BR-09: never delete). |

## Tables owned by this FR

| Table | Entity | File |
| --- | --- | --- |
| `sales.cases` | `SalesCase` | `domain/SalesCase.java` |
| `sales.case_items` | `CaseItem` | `domain/CaseItem.java` |
| `sales.case_inspections` | `CaseInspection` | `domain/CaseInspection.java` |
| `sales.case_resolutions` | `CaseResolution` | `domain/CaseResolution.java` |
| `sales.case_messages` | `CaseMessage` | `domain/CaseMessage.java` |
| `sales.credit_notes` | `CreditNote` | `domain/CreditNote.java` |

The columns are in `src/main/resources/db/migration/V2026_12_14_09xx__sales_tables.sql`.
Need a new column? Add a **new** migration (docs/06-database-guide.md), then add the field to the entity, the DTOs and the mapper.

## Business rules

- **BR-07** the person who created a record cannot approve it: `businessrules/br07_maker_checker/MakerCheckerRule.java`
- **BR-09** nothing is deleted: cancel, void, deactivate or adjust instead: `businessrules/br09_no_delete/NoDeletePolicy.java`

Call the rule class from your service. Never copy its logic.

## Your TODO list

- [ ] `service/SalesCaseService.java` → `beforeCreate`: check the new row against the business rules for this FR.
- [ ] `service/SalesCaseService.java` → `beforeUpdate`: block changes the current status does not allow.
- [ ] `service/SalesCaseService.java` → `inspect`: Start the inspection.
- [ ] `service/SalesCaseService.java` → `propose`: Propose a resolution.
- [ ] `service/SalesCaseService.java` → `resolve`: call BR-07 before the status changes. Approve the resolution (credit note / replacement). BR-07 maker-checker on the resolution.
- [ ] `service/SalesCaseService.java` → `reject`: Reject the claim.
- [ ] `service/SalesCaseService.java` → `close`: Close the case.
- [ ] `service/SalesCaseService.java` → `addCaseItem`: check the parent status allows new items.
- [ ] `service/SalesCaseService.java` → `addCaseInspection`: check the parent status allows new inspections.
- [ ] `service/SalesCaseService.java` → `addCaseResolution`: check the parent status allows new resolutions.
- [ ] `service/SalesCaseService.java` → `addCaseMessage`: check the parent status allows new messages.
- [ ] `service/CreditNoteService.java` → `beforeCreate`: check the new row against the business rules for this FR.
- [ ] `service/CreditNoteService.java` → `beforeUpdate`: block changes the current status does not allow.
- [ ] `service/CreditNoteService.java` → `submit`: Send for approval.
- [ ] `service/CreditNoteService.java` → `approve`: call BR-07 before the status changes. Approve the credit note. BR-07 maker-checker.
- [ ] `service/CreditNoteService.java` → `void`: call BR-09 before the status changes. Void (BR-09: never delete).
- [ ] Tests: add `src/test/java/lk/timbertrack/sales/fr41_returns_complaints/` tests for every endpoint you finish (see docs/08-testing.md).

Find every place quickly: search the package for `TODO(FR-41)` and `NotImplementedYetException`.

## Folder layout

```
fr41_returns_complaints/
├── api/          controllers (HTTP only) and api/dto (request and response records)
├── service/      business logic, mappers
├── domain/       JPA entities (one per table this FR owns)
└── repository/   Spring Data repositories (only services use them)
```

## Done when

- Every TODO above is ticked, and no `NotImplementedYetException` is left in this package.
- `./mvnw verify` passes, with tests for the happy path and each error case.
- The frontend screen in `src/modules/sales/fr-41-returns-complaints` works against your endpoints.
