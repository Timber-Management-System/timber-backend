# FR-09 Permit documents

| | |
| --- | --- |
| Package | `src/main/java/lk/timbertrack/licence/fr09_permit_documents` |
| Java package | `lk.timbertrack.licence.fr09_permit_documents` |
| Frontend folder | `src/modules/licence-permit/fr-09-permit-documents` in timber-frontend |
| Branch | `feature/fr-09-permit-documents` |
| Owner (week plan) | D05 |
| Permission area | `LICENCES_PERMITS` |

Read [docs/16-developer-guide.md](../../../../../../../docs/16-developer-guide.md) (step-by-step guide) first if this is your first FR.

## Endpoints

"Works" = already runs end to end (try it in Swagger UI). "Works + TODO checks" = runs, but the business checks marked TODO
are still yours to add. "501 TODO" = returns `501 NOT_IMPLEMENTED` until you build it.

| Method | Path | Permission | State | What it does |
| --- | --- | --- | --- | --- |
| GET | /api/v1/licence-permit/permit-documents | LICENCES_PERMITS.READ | Works | List licence.permit_documents (paging, filters, sort, q) |
| GET | /api/v1/licence-permit/permit-documents/{id} | LICENCES_PERMITS.READ | Works | Get one row |
| POST | /api/v1/licence-permit/permit-documents | LICENCES_PERMITS.CREATE | Works + TODO checks | Create (beforeCreate hook) |
| PUT | /api/v1/licence-permit/permit-documents/{id} | LICENCES_PERMITS.UPDATE | Works + TODO checks | Partial update with version (beforeUpdate hook) |
| GET | /api/v1/licence-permit/permit-documents/readiness | LICENCES_PERMITS.READ | 501 TODO | Per permit: which required documents are present, missing or expired (COMPLIANT / PENDING / MISSING / EXPIRED). |

## Tables owned by this FR

| Table | Entity | File |
| --- | --- | --- |
| `licence.permit_documents` | `PermitDocument` | `domain/PermitDocument.java` |

The columns are in `src/main/resources/db/migration/V2026_12_14_09xx__licence_tables.sql`.
Need a new column? Add a **new** migration (docs/06-database-guide.md), then add the field to the entity, the DTOs and the mapper.

## Business rules

No business rule is owned by this FR.

Call the rule class from your service. Never copy its logic.

## Your TODO list

- [ ] `service/PermitDocumentService.java` → `beforeCreate`: check the new row against the business rules for this FR.
- [ ] `service/PermitDocumentService.java` → `beforeUpdate`: block changes the current status does not allow.
- [ ] `service/PermitDocumentsExtrasService.java` → `readiness` (now 501): Per permit: which required documents are present, missing or expired (COMPLIANT / PENDING / MISSING / EXPIRED). Replace `JsonNode` with a DTO record.
- [ ] Tests: add `src/test/java/lk/timbertrack/licence/fr09_permit_documents/` tests for every endpoint you finish (see docs/08-testing.md).

Find every place quickly: search the package for `TODO(FR-09)` and `NotImplementedYetException`.

## Folder layout

```
fr09_permit_documents/
├── api/          controllers (HTTP only) and api/dto (request and response records)
├── service/      business logic, mappers
├── domain/       JPA entities (one per table this FR owns)
└── repository/   Spring Data repositories (only services use them)
```

## Done when

- Every TODO above is ticked, and no `NotImplementedYetException` is left in this package.
- `./mvnw verify` passes, with tests for the happy path and each error case.
- The frontend screen in `src/modules/licence-permit/fr-09-permit-documents` works against your endpoints.
